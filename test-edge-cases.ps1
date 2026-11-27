# ==============================================================================
# CraveFlow - Specific Feature Verification Script
# Tests Address Deletion Guard, Editing, Contamination Cleaning, Service Area
# ==============================================================================
param(
    [string]$BaseUrl = "http://localhost:8081/api"
)

$ErrorActionPreference = "Stop"

function Write-Pass {
    param([string]$Message)
    Write-Host "  [PASS] $Message" -ForegroundColor Green
}

function Write-Fail {
    param([string]$Message)
    Write-Host "  [FAIL] $Message" -ForegroundColor Red
    exit 1
}

Write-Host "`n--- Running Specific Address & Checkout Edge Case Tests ---" -ForegroundColor Cyan

# 1. Register test user
$uid = [Guid]::NewGuid().ToString().Substring(0, 8)
$regBody = @{ name = "Address Tester"; email = "addr_$uid@test.com"; password = "Password123!" } | ConvertTo-Json
$regRes = Invoke-RestMethod -Uri "$BaseUrl/auth/register" -Method Post -Body $regBody -ContentType "application/json"
$auth = @{ Authorization = "Bearer $($regRes.accessToken)" }
Write-Pass "Registered test user: addr_$uid@test.com"

# 2. Add first address (in Shahbad Markanda)
$addr1Body = @{
    label = "Home"
    addressLine1 = "338 Sec 1 Part 2 Huda Shahbad Markanda bangalore"
    city = "bangalore"
    state = "Karnataka"
    postalCode = "136135"
} | ConvertTo-Json
$addr1 = Invoke-RestMethod -Uri "$BaseUrl/addresses" -Method Post -Body $addr1Body -Headers $auth -ContentType "application/json"

# Verify address contamination cleanup
if ($addr1.city -ne "Shahbad Markanda" -or $addr1.state -ne "Haryana") {
    Write-Fail "Contamination clean failed! City is $($addr1.city), State is $($addr1.state)"
}
if ($addr1.addressLine1 -like "*bangalore*") {
    Write-Fail "Contamination clean failed! AddressLine1 still contains bangalore: $($addr1.addressLine1)"
}
Write-Pass "Contamination cleaning verified! 'bangalore' stripped from addressLine1, city sanitized to '$($addr1.city)', state to '$($addr1.state)'."

# 3. Attempt to delete ONLY address -> MUST BE REJECTED
$deleteRejected = $false
try {
    Invoke-RestMethod -Uri "$BaseUrl/addresses/$($addr1.id)" -Method Delete -Headers $auth
} catch {
    $deleteRejected = $true
    $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    $errJson = $reader.ReadToEnd() | ConvertFrom-Json
    if ($errJson.message -like "*Cannot delete your only saved address*") {
        Write-Pass "Guard verified: Deleting only saved address blocked with friendly error: '$($errJson.message)'"
    } else {
        Write-Fail "Unexpected error message when deleting only address: $($errJson.message)"
    }
}
if (-not $deleteRejected) {
    Write-Fail "User was allowed to delete their only saved address!"
}

# 4. Edit the address via PUT
$editBody = @{
    label = "Office"
    addressLine1 = "Shop 10, Model Town Market"
    addressLine2 = "Opposite Main Park"
    city = "Shahbad Markanda"
    state = "Haryana"
    postalCode = "136135"
} | ConvertTo-Json
$edited = Invoke-RestMethod -Uri "$BaseUrl/addresses/$($addr1.id)" -Method Put -Body $editBody -Headers $auth -ContentType "application/json"
if ($edited.label -ne "Office" -or $edited.addressLine1 -ne "Shop 10, Model Town Market") {
    Write-Fail "Address update failed!"
}
Write-Pass "Address editing verified! Label updated to '$($edited.label)', addressLine1 to '$($edited.addressLine1)'."

# 5. Add second address
$addr2Body = @{
    label = "Parents"
    addressLine1 = "House 45, Ladwa Road"
    city = "Shahbad Markanda"
    state = "Haryana"
    postalCode = "136135"
} | ConvertTo-Json
$addr2 = Invoke-RestMethod -Uri "$BaseUrl/addresses" -Method Post -Body $addr2Body -Headers $auth -ContentType "application/json"
Write-Pass "Added second address (ID: $($addr2.id))."

$allAddrs = Invoke-RestMethod -Uri "$BaseUrl/addresses" -Headers $auth
if ($allAddrs.Count -ne 2) { Write-Fail "Expected 2 active addresses, got $($allAddrs.Count)" }
Write-Pass "User now has $($allAddrs.Count) active addresses."

# 6. Delete address 2 (now that user has 2 addresses, this should succeed)
Invoke-RestMethod -Uri "$BaseUrl/addresses/$($addr2.id)" -Method Delete -Headers $auth
$remainingAddrs = Invoke-RestMethod -Uri "$BaseUrl/addresses" -Headers $auth
if ($remainingAddrs.Count -ne 1) { Write-Fail "Expected 1 active address after deletion, got $($remainingAddrs.Count)" }
Write-Pass "Multiple address deletion verified! Address soft-deleted, 1 active address remains."

# 7. Cash on Delivery order flow
$restaurants = Invoke-RestMethod -Uri "$BaseUrl/restaurants"
$rest = $restaurants.content[0]
$menu = Invoke-RestMethod -Uri "$BaseUrl/restaurants/$($rest.id)/menu"
$firstItem = $menu.categories[0].items[0]

$cartAdd = @{ foodItemId = $firstItem.id; quantity = 1 } | ConvertTo-Json
Invoke-RestMethod -Uri "$BaseUrl/cart/items" -Method Post -Body $cartAdd -Headers $auth -ContentType "application/json" | Out-Null

$orderBody = @{ deliveryAddressId = $addr1.id; specialInstructions = "COD Test" } | ConvertTo-Json
$order = Invoke-RestMethod -Uri "$BaseUrl/orders" -Method Post -Body $orderBody -Headers $auth -ContentType "application/json"
Write-Pass "Order created for COD test (ID: $($order.id))."

$codRes = Invoke-RestMethod -Uri "$BaseUrl/payments/cod" -Method Post -Body (@{ orderId = $order.id } | ConvertTo-Json) -Headers $auth -ContentType "application/json"
if ($codRes.status -ne "PENDING" -or $codRes.method -ne "CASH_ON_DELIVERY") {
    Write-Fail "COD payment failed: $($codRes.status) / $($codRes.method)"
}
Write-Pass "Cash on Delivery payment processed! Status: $($codRes.status), Method: $($codRes.method)"

Write-Host "`nAll Address & Checkout Edge Case Tests PASSED 100%!" -ForegroundColor Green
