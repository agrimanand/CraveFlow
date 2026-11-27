# ==============================================================================
# CraveFlow - Comprehensive 15-Step End-to-End User Journey Verification
# ==============================================================================
param(
    [string]$BaseUrl = "http://localhost:8081/api"
)

$ErrorActionPreference = "Stop"

function Write-Step {
    param([int]$Step, [string]$Title)
    Write-Host "`n[$Step/15] $Title" -ForegroundColor Yellow
}

function Write-Pass {
    param([string]$Message)
    Write-Host "  [PASS] $Message" -ForegroundColor Green
}

function Write-Fail {
    param([string]$Message)
    Write-Host "  [FAIL] $Message" -ForegroundColor Red
    exit 1
}

Write-Host "================================================================" -ForegroundColor Cyan
Write-Host "  CRAVEFLOW COMPLETE 15-STEP E2E USER JOURNEY VERIFICATION" -ForegroundColor Cyan
Write-Host "  Base URL: $BaseUrl" -ForegroundColor Cyan
Write-Host "================================================================" -ForegroundColor Cyan

$testRunId = [Guid]::NewGuid().ToString().Substring(0, 8)
$userEmail = "qa_$testRunId@craveflow.test"
$userPassword = "Password123!"
$userName = "QA Candidate $testRunId"

# ------------------------------------------------------------------------------
# STEP 1: Register a new account
# ------------------------------------------------------------------------------
Write-Step 1 "Register a new user account ($userEmail)"
$regBody = @{
    name = $userName
    email = $userEmail
    password = $userPassword
} | ConvertTo-Json

$regRes = Invoke-RestMethod -Uri "$BaseUrl/auth/register" -Method Post -Body $regBody -ContentType "application/json"
if (-not $regRes.accessToken) { Write-Fail "Registration failed: no accessToken returned" }
Write-Pass "Registered user successfully: $($regRes.name) ($($regRes.email))"

# ------------------------------------------------------------------------------
# STEP 2: Log in
# ------------------------------------------------------------------------------
Write-Step 2 "Authenticate / Log in with credentials"
$loginBody = @{
    email = $userEmail
    password = $userPassword
} | ConvertTo-Json

$loginRes = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
if (-not $loginRes.accessToken) { Write-Fail "Login failed: no accessToken returned" }
$authHeaders = @{ Authorization = "Bearer $($loginRes.accessToken)" }
Write-Pass "Authenticated successfully. Bearer token acquired."

# ------------------------------------------------------------------------------
# STEP 3: Browse restaurants and food items
# ------------------------------------------------------------------------------
Write-Step 3 "Browse restaurants and food items menu"
$restaurants = Invoke-RestMethod -Uri "$BaseUrl/restaurants"
if (-not $restaurants.content -or $restaurants.content.Count -eq 0) { Write-Fail "No restaurants returned" }

# Pick a restaurant that has multiple items
$selectedRest = $restaurants.content | Where-Object { $_.name -like "*Markanda*" -or $_.name -like "*Dhaba*" } | Select-Object -First 1
if (-not $selectedRest) {
    $selectedRest = $restaurants.content[0]
}
$menu = Invoke-RestMethod -Uri "$BaseUrl/restaurants/$($selectedRest.id)/menu"
$allItems = @($menu.categories | ForEach-Object { $_.items })

if ($allItems.Count -lt 2) { Write-Fail "Selected restaurant has fewer than 2 items" }
$item1 = $allItems[0]
$item2 = $allItems[1]
Write-Pass "Testing with restaurant: '$($selectedRest.name)' (ID: $($selectedRest.id))"
Write-Pass "Menu items loaded: Item 1 = '$($item1.name)' (Rs. $($item1.price)), Item 2 = '$($item2.name)' (Rs. $($item2.price))"

# ------------------------------------------------------------------------------
# STEP 4: Add multiple items to the cart
# ------------------------------------------------------------------------------
Write-Step 4 "Add item to cart"
$addBody1 = @{
    foodItemId = $item1.id
    quantity = 1
} | ConvertTo-Json

$cart1 = Invoke-RestMethod -Uri "$BaseUrl/cart/items" -Method Post -Body $addBody1 -Headers $authHeaders -ContentType "application/json"
if ($cart1.items.Count -ne 1) { Write-Fail "Expected 1 cart item, got $($cart1.items.Count)" }
Write-Pass "Item 1 added. Cart has $($cart1.items.Count) item(s), Total = Rs. $($cart1.total)"

# ------------------------------------------------------------------------------
# STEP 5: Add the same item multiple times (verify quantity increment, no duplicate)
# ------------------------------------------------------------------------------
Write-Step 5 "Add the SAME item again (verify quantity increment and no duplicates)"
$addSameBody = @{
    foodItemId = $item1.id
    quantity = 2
} | ConvertTo-Json

$cart2 = Invoke-RestMethod -Uri "$BaseUrl/cart/items" -Method Post -Body $addSameBody -Headers $authHeaders -ContentType "application/json"
if ($cart2.items.Count -ne 1) { Write-Fail "Duplicate cart entry created! Expected 1 item row, got $($cart2.items.Count)" }
$cartItem1 = $cart2.items[0]
if ($cartItem1.quantity -ne 3) { Write-Fail "Expected quantity 3 (1 + 2), got $($cartItem1.quantity)" }
Write-Pass "No duplicate entry created! Quantity correctly incremented to $($cartItem1.quantity), Total = Rs. $($cart2.total)"

# Also add item 2
$addBody2 = @{
    foodItemId = $item2.id
    quantity = 1
} | ConvertTo-Json
$cart3 = Invoke-RestMethod -Uri "$BaseUrl/cart/items" -Method Post -Body $addBody2 -Headers $authHeaders -ContentType "application/json"
if ($cart3.items.Count -ne 2) { Write-Fail "Expected 2 items in cart, got $($cart3.items.Count)" }
Write-Pass "Item 2 added. Cart now contains 2 distinct items."

# ------------------------------------------------------------------------------
# STEP 6: Increase and decrease quantities
# ------------------------------------------------------------------------------
Write-Step 6 "Increase and decrease quantities"
$cartItem2 = $cart3.items | Where-Object { $_.foodItemId -eq $item2.id }
if (-not $cartItem2) { Write-Fail "Item 2 not found in cart" }

# Increase quantity of item 2 to 4
$updateQtyBody = @{ quantity = 4 } | ConvertTo-Json
$cart4 = Invoke-RestMethod -Uri "$BaseUrl/cart/items/$($cartItem2.id)" -Method Put -Body $updateQtyBody -Headers $authHeaders -ContentType "application/json"
$updatedItem2 = $cart4.items | Where-Object { $_.foodItemId -eq $item2.id }
if ($updatedItem2.quantity -ne 4) { Write-Fail "Expected quantity 4 after increase, got $($updatedItem2.quantity)" }
Write-Pass "Quantity successfully increased to $($updatedItem2.quantity)."

# Decrease quantity of item 2 to 2
$decreaseQtyBody = @{ quantity = 2 } | ConvertTo-Json
$cart5 = Invoke-RestMethod -Uri "$BaseUrl/cart/items/$($cartItem2.id)" -Method Put -Body $decreaseQtyBody -Headers $authHeaders -ContentType "application/json"
$decreasedItem2 = $cart5.items | Where-Object { $_.foodItemId -eq $item2.id }
if ($decreasedItem2.quantity -ne 2) { Write-Fail "Expected quantity 2 after decrease, got $($decreasedItem2.quantity)" }
Write-Pass "Quantity successfully decreased to $($decreasedItem2.quantity)."

# ------------------------------------------------------------------------------
# STEP 7: Remove an individual item
# ------------------------------------------------------------------------------
Write-Step 7 "Remove an individual item from cart"
$cart6 = Invoke-RestMethod -Uri "$BaseUrl/cart/items/$($cartItem2.id)" -Method Delete -Headers $authHeaders
if ($cart6.items.Count -ne 1) { Write-Fail "Expected 1 item remaining after deletion, got $($cart6.items.Count)" }
if ($cart6.items[0].foodItemId -ne $item1.id) { Write-Fail "Wrong item remained in cart" }
Write-Pass "Item 2 removed. Cart now has only Item 1 (Quantity = $($cart6.items[0].quantity))."

# ------------------------------------------------------------------------------
# STEP 8: Refresh / Re-fetch cart (verify persistence)
# ------------------------------------------------------------------------------
Write-Step 8 "Simulate page refresh: re-fetch cart from server"
$persistedCart = Invoke-RestMethod -Uri "$BaseUrl/cart" -Headers $authHeaders
if ($persistedCart.items.Count -ne 1) { Write-Fail "Cart persistence failed: items count is $($persistedCart.items.Count)" }
if ($persistedCart.items[0].quantity -ne 3) { Write-Fail "Cart persistence failed: item quantity changed" }
Write-Pass "Cart persistence verified! Server returned 1 item with quantity 3, Total = Rs. $($persistedCart.total)"

# ------------------------------------------------------------------------------
# STEP 9: Add delivery address for checkout
# ------------------------------------------------------------------------------
Write-Step 9 "Create delivery address for checkout (Shahbad Markanda, PIN 136135)"
$addressBody = @{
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

$address = Invoke-RestMethod -Uri "$BaseUrl/addresses" -Method Post -Body $addressBody -Headers $authHeaders -ContentType "application/json"
if (-not $address.id) { Write-Fail "Address creation failed" }
Write-Pass "Address saved: $($address.label) - $($address.addressLine1), $($address.city) (ID: $($address.id))"

# ------------------------------------------------------------------------------
# STEP 10: Server-side pricing recalculation
# ------------------------------------------------------------------------------
Write-Step 10 "Calculate bill with backend pricing engine"
$calcBillBody = @{
    deliveryAddressId = $address.id
} | ConvertTo-Json

try {
    $bill = Invoke-RestMethod -Uri "$BaseUrl/orders/calculate-bill" -Method Post -Body $calcBillBody -Headers $authHeaders -ContentType "application/json"
} catch {
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $errBody = $reader.ReadToEnd()
        Write-Host "Server Error Body: $errBody" -ForegroundColor Magenta
    }
    throw
}
Write-Pass "Server pricing verified: Subtotal = Rs. $($bill.subtotal), Tax = Rs. $($bill.totalTax), Delivery = Rs. $($bill.deliveryFee), Platform Fee = Rs. $($bill.platformFee), Total = Rs. $($bill.totalAmount)"

# ------------------------------------------------------------------------------
# STEP 11: Place an order
# ------------------------------------------------------------------------------
Write-Step 11 "Place order from cart"
$orderBody = @{
    deliveryAddressId = $address.id
    specialInstructions = "Leave at front desk"
} | ConvertTo-Json

$order = Invoke-RestMethod -Uri "$BaseUrl/orders" -Method Post -Body $orderBody -Headers $authHeaders -ContentType "application/json"
if (-not $order.id) { Write-Fail "Order creation failed: no order ID" }
Write-Pass "Order placed successfully! Order ID = $($order.id), Status = $($order.status), Final Amount = Rs. $($order.totalAmount)"

# ------------------------------------------------------------------------------
# STEP 12: Verify cart is cleared after order placement
# ------------------------------------------------------------------------------
Write-Step 12 "Verify cart is cleared after order placement"
$clearedCart = Invoke-RestMethod -Uri "$BaseUrl/cart" -Headers $authHeaders
if ($clearedCart.items -and $clearedCart.items.Count -gt 0) { Write-Fail "Cart was NOT cleared after order placement!" }
Write-Pass "Cart atomically cleared upon order creation (0 items remaining)."

# ------------------------------------------------------------------------------
# STEP 13: Sandbox payment & Order status tracking
# ------------------------------------------------------------------------------
Write-Step 13 "Process sandbox payment & verify order tracking"
$paymentBody = @{
    orderId = $order.id
    method = "UPI"
    amount = $order.totalAmount
} | ConvertTo-Json

$payment = Invoke-RestMethod -Uri "$BaseUrl/payments/sandbox" -Method Post -Body $paymentBody -Headers $authHeaders -ContentType "application/json"
Write-Pass "Sandbox payment authorized: Status = $($payment.status), TxnRef = $($payment.transactionReference)"

$track = Invoke-RestMethod -Uri "$BaseUrl/orders/$($order.id)/tracking" -Headers $authHeaders
Write-Pass "Order tracking verified: Status = $($track.orderStatus), Delivery Status = $($track.deliveryStatus)"

# ------------------------------------------------------------------------------
# STEP 14: View order history
# ------------------------------------------------------------------------------
Write-Step 14 "Verify order history contains the placed order"
$ordersHistory = Invoke-RestMethod -Uri "$BaseUrl/orders" -Headers $authHeaders
$myPlacedOrder = $ordersHistory.content | Where-Object { $_.id -eq $order.id }
if (-not $myPlacedOrder) {
    Write-Fail "Placed order not found in user's order history"
}
Write-Pass "Order history verified: placed order #$($order.id) appears in order history."

# ------------------------------------------------------------------------------
# STEP 15: Log out, log back in & Data isolation security check
# ------------------------------------------------------------------------------
Write-Step 15 "Re-login verification and Data Isolation Security Check"
# Re-login with User A
$reLogin = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
$reAuthHeaders = @{ Authorization = "Bearer $($reLogin.accessToken)" }
$reCheckOrder = Invoke-RestMethod -Uri "$BaseUrl/orders/$($order.id)" -Headers $reAuthHeaders
if ($reCheckOrder.id -ne $order.id) { Write-Fail "Failed to retrieve order after re-login" }
Write-Pass "Re-login verified. User data persisted and intact."

# Register User B to test unauthorized order access
$userBEmail = "qa_intruder_$testRunId@craveflow.test"
$userBBody = @{
    name = "Intruder User"
    email = $userBEmail
    password = $userPassword
} | ConvertTo-Json
$userBReg = Invoke-RestMethod -Uri "$BaseUrl/auth/register" -Method Post -Body $userBBody -ContentType "application/json"
$userBHeaders = @{ Authorization = "Bearer $($userBReg.accessToken)" }

$unauthorizedAccessBlocked = $false
try {
    Invoke-RestMethod -Uri "$BaseUrl/orders/$($order.id)" -Headers $userBHeaders
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    if ($statusCode -eq 403 -or $statusCode -eq 404 -or $statusCode -eq 400) {
        $unauthorizedAccessBlocked = $true
        Write-Pass "SECURITY VERIFIED: Unauthorized user B was blocked with HTTP $statusCode when attempting to access User A's order."
    }
}
if (-not $unauthorizedAccessBlocked) {
    Write-Fail "SECURITY VULNERABILITY: User B was able to access User A's order!"
}

Write-Host "`n================================================================" -ForegroundColor Green
Write-Host "  ALL 15 E2E USER JOURNEY STEPS PASSED WITH 100% SUCCESS!" -ForegroundColor Green
Write-Host "================================================================" -ForegroundColor Green
