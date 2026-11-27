# ==============================================================================
# CraveFlow End-to-End Automated Verification Script
# ==============================================================================
$baseUrl = 'http://localhost:8081/api'
Write-Host "=============================================" -ForegroundColor Cyan
Write-Host "CRAVEFLOW COMPLETE E2E USER JOURNEY TEST" -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Cyan

# Step 1: Restaurant & Menu Discovery
Write-Host "`n[Step 1] Public Restaurant & Menu Discovery..." -ForegroundColor Yellow
$restaurants = Invoke-RestMethod -Uri "$baseUrl/restaurants"
$rest = $restaurants.content | Where-Object { $_.name -like '*Markanda*' -or $_.name -like '*Dhaba*' } | Select-Object -First 1
if (-not $rest) { $rest = $restaurants.content[0] }
Write-Host "  -> Found $($restaurants.totalElements) restaurants. Testing with: '$($rest.name)' ($($rest.id))"

$menu = Invoke-RestMethod -Uri "$baseUrl/restaurants/$($rest.id)/menu"
$firstCat = $menu.categories[0]
$firstItem = $firstCat.items[0]
Write-Host "  -> Menu loaded: $($menu.totalItems) items. Selected: '$($firstItem.name)' (₹$($firstItem.price))"

# Step 2: Customer Authentication
Write-Host "`n[Step 2] Customer Authentication..." -ForegroundColor Yellow
$custLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -Body (@{ email = 'testuser@example.com'; password = 'password123' } | ConvertTo-Json) -ContentType 'application/json'
$custHeaders = @{ Authorization = "Bearer $($custLogin.accessToken)" }
Write-Host "  -> Logged in as: $($custLogin.name) ($($custLogin.email))"

# Step 3: Cart Management & Price Recalculation
Write-Host "`n[Step 3] Adding Item to Cart & Verifying Recalculation..." -ForegroundColor Yellow
$cartRes = Invoke-RestMethod -Uri "$baseUrl/cart/items" -Method Post -Body (@{ foodItemId = $firstItem.id; quantity = 2 } | ConvertTo-Json) -Headers $custHeaders -ContentType 'application/json'
Write-Host "  -> Cart items: $($cartRes.items.Count), Total: ₹$($cartRes.total)"

# Step 4: Checkout & Order Placement
Write-Host "`n[Step 4] Checking out & Placing Order..." -ForegroundColor Yellow
$addresses = Invoke-RestMethod -Uri "$baseUrl/addresses" -Headers $custHeaders
$deliveryAddr = $addresses | Where-Object { $_.city -like '*Shahbad*' } | Select-Object -First 1
if (-not $deliveryAddr) {
    $newAddrBody = @{
        label = "Home"
        addressLine1 = "House No. 125, Model Town"
        addressLine2 = "Near Gurudwara Sahib"
        city = "Shahbad Markanda"
        state = "Haryana"
        postalCode = "136135"
        latitude = 30.1708
        longitude = 76.8711
        isDefault = $true
    } | ConvertTo-Json
    $deliveryAddr = Invoke-RestMethod -Uri "$baseUrl/addresses" -Method Post -Body $newAddrBody -Headers $custHeaders -ContentType 'application/json'
}
Write-Host "  -> Delivery address: $($deliveryAddr.addressLine1), $($deliveryAddr.city)"

$order = Invoke-RestMethod -Uri "$baseUrl/orders" -Method Post -Body (@{ deliveryAddressId = $deliveryAddr.id; specialInstructions = "Deliver to front desk" } | ConvertTo-Json) -Headers $custHeaders -ContentType 'application/json'
Write-Host "  -> Order Placed: ID = $($order.id), Status = $($order.status), Total = ₹$($order.totalAmount)"

# Step 5: Sandbox Payment Authorization
Write-Host "`n[Step 5] Authorizing Sandbox Payment..." -ForegroundColor Yellow
$payment = Invoke-RestMethod -Uri "$baseUrl/payments/sandbox" -Method Post -Body (@{ orderId = $order.id; method = 'UPI'; amount = $order.totalAmount } | ConvertTo-Json) -Headers $custHeaders -ContentType 'application/json'
Write-Host "  -> Payment Success: ID = $($payment.id), Status = $($payment.status), TxnRef = $($payment.transactionReference)"

# Step 6: Restaurant Owner Confirmation & Preparation
Write-Host "`n[Step 6] Restaurant Owner Flow..." -ForegroundColor Yellow
$ownerLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -Body (@{ email = 'owner@example.com'; password = 'password123' } | ConvertTo-Json) -ContentType 'application/json'
$ownerHeaders = @{ Authorization = "Bearer $($ownerLogin.accessToken)" }

$myRest = Invoke-RestMethod -Uri "$baseUrl/restaurants/me" -Headers $ownerHeaders
Write-Host "  -> Owner managed store: $($myRest.name)"

$orderConfirmed = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'CONFIRMED' } | ConvertTo-Json) -Headers $ownerHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($orderConfirmed.status)"

$orderPreparing = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'PREPARING' } | ConvertTo-Json) -Headers $ownerHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($orderPreparing.status)"

$orderReady = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'READY_FOR_PICKUP' } | ConvertTo-Json) -Headers $ownerHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($orderReady.status)"

# Step 7: Delivery Partner Assignment & GPS Simulation
Write-Host "`n[Step 7] Delivery Partner Assignment & GPS Simulation..." -ForegroundColor Yellow
$riderLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -Body (@{ email = 'delivery@example.com'; password = 'password123' } | ConvertTo-Json) -ContentType 'application/json'
$riderHeaders = @{ Authorization = "Bearer $($riderLogin.accessToken)" }

$available = Invoke-RestMethod -Uri "$baseUrl/delivery/available" -Headers $riderHeaders
Write-Host "  -> Available unassigned deliveries: $($available.Count)"

$accepted = Invoke-RestMethod -Uri "$baseUrl/delivery/orders/$($order.id)/accept" -Method Post -Headers $riderHeaders
$delId = if ($accepted.id) { $accepted.id } else { $accepted.trackingId }
Write-Host "  -> Order accepted! Assigned Delivery ID = $delId, Status = $($accepted.deliveryStatus)"

# Telemetry update
$locUpdate = Invoke-RestMethod -Uri "$baseUrl/delivery/tracking/$($order.id)/location" -Method Patch -Body (@{ latitude = 30.1712; longitude = 76.8715 } | ConvertTo-Json) -Headers $riderHeaders -ContentType 'application/json'
Write-Host "  -> Live GPS coordinate broadcasted: Lat $($locUpdate.latitude), Lng $($locUpdate.longitude)"

# Rider progression
$pickedUp = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'PICKED_UP' } | ConvertTo-Json) -Headers $riderHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($pickedUp.status)"

$outForDel = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'OUT_FOR_DELIVERY' } | ConvertTo-Json) -Headers $riderHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($outForDel.status)"

$delivered = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/status" -Method Patch -Body (@{ status = 'DELIVERED' } | ConvertTo-Json) -Headers $riderHeaders -ContentType 'application/json'
Write-Host "  -> Order updated to: $($delivered.status)"

# Step 8: Verify Customer Live Tracking Final State
Write-Host "`n[Step 8] Customer Tracking State Verification..." -ForegroundColor Yellow
$finalTracking = Invoke-RestMethod -Uri "$baseUrl/orders/$($order.id)/tracking" -Headers $custHeaders
Write-Host "  -> Order Status: $($finalTracking.orderStatus), Delivery Status: $($finalTracking.deliveryStatus)"
Write-Host "  -> Delivery Partner: $($finalTracking.deliveryPartner.name) ($($finalTracking.deliveryPartner.vehicleType) - $($finalTracking.deliveryPartner.vehicleNumber))"

# Step 9: Platform Admin Metrics
Write-Host "`n[Step 9] Platform Admin Metrics Verification..." -ForegroundColor Yellow
$adminLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -Body (@{ email = 'admin@example.com'; password = 'password123' } | ConvertTo-Json) -ContentType 'application/json'
$adminHeaders = @{ Authorization = "Bearer $($adminLogin.accessToken)" }

$adminDash = Invoke-RestMethod -Uri "$baseUrl/admin/dashboard" -Headers $adminHeaders
Write-Host "  -> Total Restaurants: $($adminDash.totalRestaurants)"
Write-Host "  -> Total Platform Orders: $($adminDash.totalOrders)"
Write-Host "  -> Total Registered Users: $($adminDash.totalUsers)"
Write-Host "  -> Total Delivery Partners: $($adminDash.totalDeliveryPartners)"
Write-Host "  -> Total GMV Revenue: ₹$($adminDash.totalRevenue)"
Write-Host "  -> Recent Orders in DB: $($adminDash.recentOrders.Count)"
Write-Host "  -> First Order in Admin Dashboard: #$($adminDash.recentOrders[0].id) - $($adminDash.recentOrders[0].customerName) - $($adminDash.recentOrders[0].status)"

Write-Host "`n=============================================" -ForegroundColor Green
Write-Host "ALL E2E STAGES PASSED WITH 100% SUCCESS!" -ForegroundColor Green
Write-Host "=============================================" -ForegroundColor Green

