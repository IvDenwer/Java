param(
    [string]$BaseUrl = "http://localhost:8080"
)

# Demo script for the medicineapp REST API defense.
# Usage (while the app is running):
#   powershell -ExecutionPolicy Bypass -File .\demo.ps1
# For Tomcat with pharmacy-app.war use:
#   powershell -ExecutionPolicy Bypass -File .\demo.ps1 -BaseUrl "http://localhost:8080/pharmacy-app"

$ErrorActionPreference = 'Stop'
try {
    [Console]::OutputEncoding = [Text.Encoding]::UTF8
} catch {
}

$script:passed = 0
$script:failed = 0

function Write-Step([string]$Text) {
    Write-Host ""
    Write-Host "=== $Text ===" -ForegroundColor Cyan
}

function Assert-Check([string]$Name, [bool]$Condition, $Detail) {
    if ($Condition) {
        $script:passed++
        Write-Host "  [OK]   $Name" -ForegroundColor Green
    } else {
        $script:failed++
        Write-Host "  [FAIL] $Name :: $Detail" -ForegroundColor Red
    }
}

function Get-ItemCount($Data) {
    if ($null -eq $Data) { return 0 }
    if ($Data -is [System.Array]) { return $Data.Length }
    return 1
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        $Body = $null
    )

    $uri = "$BaseUrl$Path"
    $params = @{
        Uri             = $uri
        Method          = $Method
        UseBasicParsing = $true
        TimeoutSec      = 15
    }
    if ($null -ne $Body) {
        $json = if ($Body -is [string]) { $Body } else { $Body | ConvertTo-Json -Depth 5 -Compress }
        $params.ContentType = 'application/json; charset=utf-8'
        $params.Body = [Text.Encoding]::UTF8.GetBytes($json)
    }

    try {
        $r = Invoke-WebRequest @params
        $data = $null
        if ($r.Content) {
            try { $data = $r.Content | ConvertFrom-Json } catch { $data = $r.Content }
        }
        return [pscustomobject]@{
            Status      = [int]$r.StatusCode
            Data        = $data
            Raw         = $r.Content
            Location    = [string]$r.Headers['Location']
            ContentType = [string]$r.Headers['Content-Type']
        }
    } catch {
        $resp = $_.Exception.Response
        if (-not $resp) { throw }

        $raw = ''
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
            $raw = $_.ErrorDetails.Message
        } else {
            try {
                $stream = $resp.GetResponseStream()
                $reader = New-Object System.IO.StreamReader($stream, [Text.Encoding]::UTF8)
                $raw = $reader.ReadToEnd()
                $reader.Close()
            } catch {
            }
        }
        $data = $null
        if ($raw) {
            try { $data = $raw | ConvertFrom-Json } catch { $data = $raw }
        }
        return [pscustomobject]@{
            Status      = [int]$resp.StatusCode
            Data        = $data
            Raw         = $raw
            Location    = $null
            ContentType = [string]$resp.Headers['Content-Type']
        }
    }
}

Write-Host "Pharmacy API demo. Base URL: $BaseUrl"

# ---------------------------------------------------------------
Write-Step "1. Seeded data (DemoData) is already in the database"
$customers = Invoke-Api -Method Get -Path "/api/customers"
Assert-Check "GET /api/customers -> 200" ($customers.Status -eq 200) $customers.Raw
Assert-Check "seeded customers >= 2" ((Get-ItemCount $customers.Data) -ge 2) "count=$(Get-ItemCount $customers.Data)"
Write-Host ("  customers: " + (Get-ItemCount $customers.Data))

$products = Invoke-Api -Method Get -Path "/api/products"
Assert-Check "GET /api/products -> 200" ($products.Status -eq 200) $products.Raw
Assert-Check "seeded products >= 3" ((Get-ItemCount $products.Data) -ge 3) "count=$(Get-ItemCount $products.Data)"
Write-Host ("  products: " + (Get-ItemCount $products.Data))

$orders = Invoke-Api -Method Get -Path "/api/orders"
Assert-Check "GET /api/orders -> 200" ($orders.Status -eq 200) $orders.Raw
Assert-Check "seeded orders >= 1" ((Get-ItemCount $orders.Data) -ge 1) "count=$(Get-ItemCount $orders.Data)"
if ($orders.Data) {
    $firstOrder = @($orders.Data)[0]
    Write-Host ("  first order: id={0}, status={1}, totalAmount={2}, productIds=[{3}]" -f $firstOrder.id, $firstOrder.status, $firstOrder.totalAmount, ($firstOrder.productIds -join ','))
}

# ---------------------------------------------------------------
Write-Step "2. Create a customer (POST /api/customers)"
$stamp = Get-Date -Format 'HHmmss'
$customer = Invoke-Api -Method Post -Path "/api/customers" -Body @{
    name    = "Demo Customer $stamp"
    phone   = "+79990000000"
    address = "Demo street 1"
}
Assert-Check "POST customer -> 201 Created" ($customer.Status -eq 201) $customer.Raw
Assert-Check "Location header points to the new customer" ($customer.Location -match "/api/customers/$($customer.Data.id)$") $customer.Location
Assert-Check "response is JSON" ($customer.ContentType -match "application/json") $customer.ContentType
Write-Host ("  created customer id={0}, name={1}" -f $customer.Data.id, $customer.Data.name)

# ---------------------------------------------------------------
Write-Step "3. Create a product (POST /api/products)"
$product = Invoke-Api -Method Post -Path "/api/products" -Body @{
    name       = "Demo Product $stamp"
    price      = 80.0
    quantity   = 10
    supplierId = $null
}
Assert-Check "POST product -> 201 Created" ($product.Status -eq 201) $product.Raw
Assert-Check "product quantity = 10" ($product.Data.quantity -eq 10) $product.Raw
Write-Host ("  created product id={0}, price={1}, quantity={2}" -f $product.Data.id, $product.Data.price, $product.Data.quantity)

# ---------------------------------------------------------------
Write-Step "4. Create an order (POST /api/orders)"
$order = Invoke-Api -Method Post -Path "/api/orders" -Body @{
    customerId      = $customer.Data.id
    deliveryAddress = "Demo street 1"
}
Assert-Check "POST order -> 201 Created" ($order.Status -eq 201) $order.Raw
Assert-Check "new order status is NEW" ($order.Data.status -eq "NEW") $order.Raw
Assert-Check "new order totalAmount is 0" ($order.Data.totalAmount -eq 0) $order.Raw
Assert-Check "new order has empty productIds" ((Get-ItemCount $order.Data.productIds) -eq 0) $order.Raw
Assert-Check "new order has createdAt" ($null -ne $order.Data.createdAt) $order.Raw
Write-Host ("  created order id={0}, createdAt={1}" -f $order.Data.id, $order.Data.createdAt)
$orderId = $order.Data.id
$createdAt = $order.Data.createdAt

# ---------------------------------------------------------------
Write-Step "5. Add a product to the order (POST /api/orders/{id}/products)"
$added = Invoke-Api -Method Post -Path "/api/orders/$orderId/products" -Body @{ productId = $product.Data.id }
Assert-Check "add product -> 200 OK" ($added.Status -eq 200) $added.Raw
Assert-Check "order totalAmount = 80" ($added.Data.totalAmount -eq 80) $added.Raw
Assert-Check "order productIds contains the product" (@($added.Data.productIds) -contains $product.Data.id) $added.Raw
Write-Host ("  order totalAmount={0}, productIds=[{1}]" -f $added.Data.totalAmount, ($added.Data.productIds -join ','))

$productAfter = Invoke-Api -Method Get -Path "/api/products/$($product.Data.id)"
Assert-Check "product quantity decreased to 9" ($productAfter.Data.quantity -eq 9) $productAfter.Raw
Write-Host ("  product quantity after purchase: {0}" -f $productAfter.Data.quantity)

# ---------------------------------------------------------------
Write-Step "6. Business rule: the same product cannot be added twice (409 Conflict)"
$again = Invoke-Api -Method Post -Path "/api/orders/$orderId/products" -Body @{ productId = $product.Data.id }
Assert-Check "second add -> 409 Conflict" ($again.Status -eq 409) $again.Raw
Assert-Check "error body is JSON with 'error'" ($again.Data -and $again.Data.error) $again.Raw
Write-Host ("  response: " + $again.Raw)

# ---------------------------------------------------------------
Write-Step "7. Change order status (PATCH /api/orders/{id}/status)"
$patched = Invoke-Api -Method Patch -Path "/api/orders/$orderId/status" -Body @{ status = "delivered" }
Assert-Check "PATCH status -> 200 OK" ($patched.Status -eq 200) $patched.Raw
Assert-Check "status changed to DELIVERED (case-insensitive input)" ($patched.Data.status -eq "DELIVERED") $patched.Raw
Write-Host ("  status now: " + $patched.Data.status)

# ---------------------------------------------------------------
Write-Step "8. Filters"
$byStatus = Invoke-Api -Method Get -Path "/api/orders?status=DELIVERED"
Assert-Check "GET /api/orders?status=DELIVERED -> 200" ($byStatus.Status -eq 200) $byStatus.Raw
$found = @($byStatus.Data | Where-Object { $_.id -eq $orderId }).Count -ge 1
Assert-Check "filtered list contains our order" $found $byStatus.Raw

$byCustomer = Invoke-Api -Method Get -Path "/api/orders?customerId=$($customer.Data.id)"
Assert-Check "GET /api/orders?customerId=... -> 200" ($byCustomer.Status -eq 200) $byCustomer.Raw
Assert-Check "customer has at least one order" ((Get-ItemCount $byCustomer.Data) -ge 1) $byCustomer.Raw

# ---------------------------------------------------------------
Write-Step "9. Update the order (PUT /api/orders/{id})"
$updated = Invoke-Api -Method Put -Path "/api/orders/$orderId" -Body @{
    customerId      = $customer.Data.id
    deliveryAddress = "Demo street 2"
    status          = "IN_PROGRESS"
    productIds      = @($product.Data.id)
    totalAmount     = 80
}
Assert-Check "PUT order -> 200 OK" ($updated.Status -eq 200) $updated.Raw
Assert-Check "address updated" ($updated.Data.deliveryAddress -eq "Demo street 2") $updated.Raw
Assert-Check "status updated to IN_PROGRESS" ($updated.Data.status -eq "IN_PROGRESS") $updated.Raw
Assert-Check "createdAt is preserved" ($updated.Data.createdAt -eq $createdAt) "$($updated.Data.createdAt) vs $createdAt"

# ---------------------------------------------------------------
Write-Step "10. Error handling"
$notFound = Invoke-Api -Method Get -Path "/api/orders/999999"
Assert-Check "GET missing order -> 404" ($notFound.Status -eq 404) $notFound.Raw
Assert-Check "404 body is JSON error" ($notFound.Data -and $notFound.Data.error) $notFound.Raw
Write-Host ("  404: " + $notFound.Raw)

$badBody = Invoke-Api -Method Post -Path "/api/customers" -Body '{"phone":"123"}'
Assert-Check "POST customer without name -> 400" ($badBody.Status -eq 400) $badBody.Raw
Assert-Check "400 body is JSON error" ($badBody.Data -and $badBody.Data.error) $badBody.Raw
Write-Host ("  400: " + $badBody.Raw)

$badId = Invoke-Api -Method Get -Path "/api/customers/abc"
Assert-Check "GET customer with non-numeric id -> 400" ($badId.Status -eq 400) $badId.Raw

$wrongPath = Invoke-Api -Method Post -Path "/api/customers/$($customer.Data.id)" -Body '{"name":"x"}'
Assert-Check "POST to entity path -> 405" ($wrongPath.Status -eq 405) $wrongPath.Raw
Write-Host ("  405: " + $wrongPath.Raw)

$badJson = Invoke-Api -Method Post -Path "/api/customers" -Body '{bad json'
Assert-Check "malformed JSON -> 400" ($badJson.Status -eq 400) $badJson.Raw

$outOfStock = Invoke-Api -Method Post -Path "/api/orders/$orderId/products" -Body '{"productId":999999}'
Assert-Check "add missing product -> 404" ($outOfStock.Status -eq 404) $outOfStock.Raw

# ---------------------------------------------------------------
Write-Step "11. Delete created objects (DELETE)"
$delOrder = Invoke-Api -Method Delete -Path "/api/orders/$orderId"
Assert-Check "DELETE order -> 204 No Content" ($delOrder.Status -eq 204) $delOrder.Raw
$orderGone = Invoke-Api -Method Get -Path "/api/orders/$orderId"
Assert-Check "deleted order returns 404" ($orderGone.Status -eq 404) $orderGone.Raw

$delProduct = Invoke-Api -Method Delete -Path "/api/products/$($product.Data.id)"
Assert-Check "DELETE product -> 204" ($delProduct.Status -eq 204) $delProduct.Raw

$delCustomer = Invoke-Api -Method Delete -Path "/api/customers/$($customer.Data.id)"
Assert-Check "DELETE customer -> 204" ($delCustomer.Status -eq 204) $delCustomer.Raw

$missingDelete = Invoke-Api -Method Delete -Path "/api/customers/999999"
Assert-Check "DELETE missing customer -> 404" ($missingDelete.Status -eq 404) $missingDelete.Raw

# ---------------------------------------------------------------
Write-Host ""
Write-Host ("=== RESULT: passed={0}, failed={1} ===" -f $script:passed, $script:failed) -ForegroundColor $(if ($script:failed -eq 0) { 'Green' } else { 'Red' })
if ($script:failed -gt 0) { exit 1 }
