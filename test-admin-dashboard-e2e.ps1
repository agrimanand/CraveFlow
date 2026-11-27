$baseUrl = "http://localhost:8081/api"
$ErrorActionPreference = "Stop"

function Assert-Condition($cond, $msg) {
    if (-not $cond) {
        Write-Host "FAIL: $msg" -ForegroundColor Red
        throw "Assertion failed: $msg"
    } else {
        Write-Host "PASS: $msg" -ForegroundColor Green
    }
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " CRAVEFLOW - RESTAURANT ADMIN DASHBOARD E2E TEST SUITE" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Authenticate Test Accounts
Write-Host "`n[1] Authenticating test accounts..." -ForegroundColor Yellow

$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$regBody = @{
    name = "Dashboard E2E Tester"
    email = "tester_$ts@example.com"
    phone = "98" + (Get-Random -Minimum 10000000 -Maximum 99999999)
    password = "password123"
} | ConvertTo-Json
$custRes = Invoke-RestMethod -Uri "$baseUrl/auth/register" -Method Post -ContentType "application/json" -Body $regBody
$custToken = $custRes.accessToken
Assert-Condition ($custToken -ne $null) "Customer registered & authenticated (Role: $($custRes.role))"

# Save verified address in Shahbad Markanda (136135)
$addrBody = @{
    label = "Home"
    addressLine1 = "Flat 4B, Model Town, Ladwa Road"
    city = "Shahbad Markanda"
    state = "Haryana"
    postalCode = "136135"
    isDefault = $true
} | ConvertTo-Json
$addr = Invoke-RestMethod -Uri "$baseUrl/addresses" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $addrBody
$addressId = $addr.id
Assert-Condition ($addressId -ne $null) "Customer delivery address registered in Shahbad Markanda 136135"

$ownerLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"owner@example.com","password":"password123"}'
$ownerToken = $ownerLogin.accessToken
Assert-Condition ($ownerToken -ne $null) "Restaurant Owner logged in (Role: $($ownerLogin.role))"

$adminLogin = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -ContentType "application/json" -Body '{"email":"admin@example.com","password":"password123"}'
$adminToken = $adminLogin.accessToken
Assert-Condition ($adminToken -ne $null) "Admin logged in (Role: $($adminLogin.role))"

# 2. Check Accessible Restaurants Summary
Write-Host "`n[2] Verifying Restaurant Switcher Endpoints..." -ForegroundColor Yellow
$ownerStores = Invoke-RestMethod -Uri "$baseUrl/admin/restaurants/summary" -Method Get -Headers @{ Authorization = "Bearer $ownerToken" }
Assert-Condition ($ownerStores.Count -ge 1) "Restaurant Owner has accessible store: $($ownerStores[0].name)"
$targetRestaurantId = $ownerStores[0].id
Write-Host "Target Restaurant: $($ownerStores[0].name) (ID: $targetRestaurantId)"

$adminStores = Invoke-RestMethod -Uri "$baseUrl/admin/restaurants/summary" -Method Get -Headers @{ Authorization = "Bearer $adminToken" }
Assert-Condition ($adminStores.Count -ge $ownerStores.Count) "Admin has access to all platform stores ($($adminStores.Count) total)"

# 3. Customer Places Order with Cash on Delivery
Write-Host "`n[3] Customer places an order with Cash on Delivery..." -ForegroundColor Yellow

# Get menu items for target restaurant
$menu = Invoke-RestMethod -Uri "$baseUrl/restaurants/$targetRestaurantId/menu" -Method Get
Assert-Condition ($menu.categories.Count -ge 1) "Restaurant menu loaded with categories"
$foodItem = $menu.categories[0].items[0]
Write-Host "Selected Item: $($foodItem.name) (₹$($foodItem.price))"

# Clear cart and add item
Invoke-RestMethod -Uri "$baseUrl/cart" -Method Delete -Headers @{ Authorization = "Bearer $custToken" }
$addCartBody = @{
    foodItemId = $foodItem.id
    quantity = 2
} | ConvertTo-Json
$cart = Invoke-RestMethod -Uri "$baseUrl/cart/items" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $addCartBody
Assert-Condition ($cart.items.Count -ge 1) "Item added to customer cart"

# Place order
$placeOrderBody = @{
    deliveryAddressId = $addressId
    specialInstructions = "Please ring doorbell, do not call."
} | ConvertTo-Json
$placedOrder = Invoke-RestMethod -Uri "$baseUrl/orders" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $placeOrderBody
$orderId = $placedOrder.id
Assert-Condition ($placedOrder.status -eq "PLACED") "Order placed successfully in PLACED status (ID: $orderId)"

# Choose Cash on Delivery
$codBody = @{
    orderId = $orderId
} | ConvertTo-Json
$codRes = Invoke-RestMethod -Uri "$baseUrl/payments/cod" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $codBody
Assert-Condition ($codRes.method -eq "CASH_ON_DELIVERY") "Payment method set to CASH_ON_DELIVERY"
Assert-Condition ($codRes.status -eq "PENDING") "Payment status is PENDING collection"

# Verify order remains PLACED after selecting COD so restaurant can review and accept/reject it
$freshOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId" -Method Get -Headers @{ Authorization = "Bearer $custToken" }
Assert-Condition ($freshOrder.status -eq "PLACED") "Order status remains PLACED pending restaurant review"

# 4. Security Check: Customer CANNOT advance order status
Write-Host "`n[4] Security Check: Customer cannot update order status..." -ForegroundColor Yellow
try {
    $custAdvanceBody = @{ status = "CONFIRMED" } | ConvertTo-Json
    Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $custAdvanceBody
    Assert-Condition $false "Customer should NOT be allowed to advance order status!"
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    Assert-Condition ($statusCode -eq 400 -or $statusCode -eq 403) "Customer status change forbidden (HTTP $statusCode)"
}

# 5. Restaurant Admin Dashboard: Incoming Queue & Metrics
Write-Host "`n[5] Restaurant Admin Dashboard: Checking Incoming Orders and Metrics..." -ForegroundColor Yellow
$stats = Invoke-RestMethod -Uri "$baseUrl/admin/dashboard-stats?restaurantId=$targetRestaurantId" -Method Get -Headers @{ Authorization = "Bearer $ownerToken" }
Assert-Condition ($stats.placedOrders -ge 1) "Dashboard metrics show incoming placedOrders: $($stats.placedOrders)"

$incomingOrders = Invoke-RestMethod -Uri "$baseUrl/admin/orders-detailed?status=PLACED&restaurantId=$targetRestaurantId" -Method Get -Headers @{ Authorization = "Bearer $ownerToken" }
$foundInQueue = $false
foreach ($o in $incomingOrders.content) {
    if ($o.id -eq $orderId) {
        $foundInQueue = $true
        Assert-Condition ($o.customerName -ne $null) "Incoming card has customer name: $($o.customerName)"
        Assert-Condition ($o.customerPhone -ne $null) "Incoming card has customer phone: $($o.customerPhone)"
        Assert-Condition ($o.deliveryAddress -ne $null) "Incoming card has delivery address: $($o.deliveryAddress)"
        Assert-Condition ($o.items.Count -ge 1) "Incoming card has ordered items list ($($o.items.Count) items)"
        Assert-Condition ($o.paymentMethod -eq "CASH_ON_DELIVERY") "Incoming card displays payment method: $($o.paymentMethod)"
        break
    }
}
Assert-Condition $foundInQueue "Order $orderId found in restaurant's incoming PLACED queue"

# 6. Restaurant Accepts Order (PLACED -> CONFIRMED)
Write-Host "`n[6] Restaurant Owner accepts order (PLACED -> CONFIRMED)..." -ForegroundColor Yellow
$acceptBody = @{ status = "CONFIRMED"; notes = "Order accepted by kitchen." } | ConvertTo-Json
$confirmedOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $acceptBody
Assert-Condition ($confirmedOrder.status -eq "CONFIRMED") "Order transitioned to CONFIRMED"
Assert-Condition ($confirmedOrder.confirmedAt -ne $null) "confirmedAt timestamp recorded: $($confirmedOrder.confirmedAt)"

# Customer tracking check
$custTracking = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId" -Method Get -Headers @{ Authorization = "Bearer $custToken" }
Assert-Condition ($custTracking.status -eq "CONFIRMED") "Customer tracking automatically reflects CONFIRMED status"

# 7. Step-by-Step Order Progression: PREPARING -> READY_FOR_PICKUP -> OUT_FOR_DELIVERY -> DELIVERED
Write-Host "`n[7] Processing full sequential pipeline..." -ForegroundColor Yellow

# Start Preparing
$prepBody = @{ status = "PREPARING"; notes = "Food is being prepared in the kitchen." } | ConvertTo-Json
$prepOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $prepBody
Assert-Condition ($prepOrder.status -eq "PREPARING") "Order transitioned to PREPARING"
Assert-Condition ($prepOrder.preparingAt -ne $null) "preparingAt timestamp recorded: $($prepOrder.preparingAt)"

# Mark Ready for Pickup
$readyBody = @{ status = "READY_FOR_PICKUP"; notes = "Order packed and ready." } | ConvertTo-Json
$readyOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $readyBody
Assert-Condition ($readyOrder.status -eq "READY_FOR_PICKUP") "Order transitioned to READY_FOR_PICKUP"
Assert-Condition ($readyOrder.readyForPickupAt -ne $null) "readyForPickupAt timestamp recorded: $($readyOrder.readyForPickupAt)"

# Dispatch (Out for Delivery)
$dispatchBody = @{ status = "OUT_FOR_DELIVERY"; notes = "Rider dispatched with food." } | ConvertTo-Json
$dispatchedOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $dispatchBody
Assert-Condition ($dispatchedOrder.status -eq "OUT_FOR_DELIVERY") "Order transitioned to OUT_FOR_DELIVERY"
Assert-Condition ($dispatchedOrder.dispatchedAt -ne $null) "dispatchedAt timestamp recorded: $($dispatchedOrder.dispatchedAt)"

# Mark Delivered
$deliveredBody = @{ status = "DELIVERED"; notes = "Order handed over to customer." } | ConvertTo-Json
$deliveredOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $deliveredBody
Assert-Condition ($deliveredOrder.status -eq "DELIVERED") "Order transitioned to DELIVERED"
Assert-Condition ($deliveredOrder.deliveredAt -ne $null) "deliveredAt timestamp recorded: $($deliveredOrder.deliveredAt)"

# 8. Reconcile Payment: Collect Cash On Delivery
Write-Host "`n[8] Reconciling Cash on Delivery payment..." -ForegroundColor Yellow
$collectRes = Invoke-RestMethod -Uri "$baseUrl/payments/order/$orderId/collect-cod" -Method Post -Headers @{ Authorization = "Bearer $ownerToken" }
Assert-Condition ($collectRes.status -eq "SUCCESS") "Payment successfully marked as SUCCESS upon cash collection"

# Final customer check
$finalCustCheck = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId" -Method Get -Headers @{ Authorization = "Bearer $custToken" }
Assert-Condition ($finalCustCheck.status -eq "DELIVERED") "Customer order tracking permanently marks DELIVERED"
Assert-Condition ($finalCustCheck.paymentStatus -eq "SUCCESS") "Customer order tracking shows payment SUCCESS"

# 9. Test Rejection / Cancellation Workflow & Sequential Validation
Write-Host "`n[9] Testing Order Rejection and Sequential State Validation..." -ForegroundColor Yellow

# Customer places second order
$cart2 = Invoke-RestMethod -Uri "$baseUrl/cart/items" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $addCartBody
$order2 = Invoke-RestMethod -Uri "$baseUrl/orders" -Method Post -Headers @{ Authorization = "Bearer $custToken" } -ContentType "application/json" -Body $placeOrderBody
$orderId2 = $order2.id
Assert-Condition ($order2.status -eq "PLACED") "Second order placed (ID: $orderId2)"

# Restaurant Owner rejects order
$rejectBody = @{ status = "CANCELLED"; notes = "Kitchen capacity exceeded." } | ConvertTo-Json
$rejectedOrder = Invoke-RestMethod -Uri "$baseUrl/orders/$orderId2/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $rejectBody
Assert-Condition ($rejectedOrder.status -eq "CANCELLED") "Order successfully rejected/cancelled"
Assert-Condition ($rejectedOrder.cancelledAt -ne $null) "cancelledAt timestamp recorded: $($rejectedOrder.cancelledAt)"

# Test invalid transition: Cannot move a CANCELLED order to DELIVERED
try {
    $invalidBody = @{ status = "DELIVERED" } | ConvertTo-Json
    Invoke-RestMethod -Uri "$baseUrl/orders/$orderId2/status" -Method Patch -Headers @{ Authorization = "Bearer $ownerToken" } -ContentType "application/json" -Body $invalidBody
    Assert-Condition $false "Should NOT allow moving CANCELLED order to DELIVERED!"
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    Assert-Condition ($statusCode -eq 400) "Invalid transition correctly rejected with HTTP 400 Bad Request"
}

# 10. Multi-Tenant Role Security
Write-Host "`n[10] Verifying Multi-Tenant Role-Based Access Control..." -ForegroundColor Yellow

# Customer cannot access admin dashboard stats
try {
    Invoke-RestMethod -Uri "$baseUrl/admin/dashboard-stats" -Method Get -Headers @{ Authorization = "Bearer $custToken" }
    Assert-Condition $false "Customer must not access admin metrics!"
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    Assert-Condition ($statusCode -eq 403) "Customer denied access to admin stats (HTTP 403 Forbidden)"
}

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host " ALL END-TO-END VERIFICATION CHECKS PASSED SUCCESSFULLY!" -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Cyan
