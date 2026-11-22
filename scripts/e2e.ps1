$base = "http://localhost:8080"
$tmp = $env:TEMP

function Call($name, $method, $path, $token, $bodyFile) {
    $h = @{}
    if ($token) { $h["Authorization"] = "Bearer $token" }
    $p = @{ Uri = "$base$path"; Method = $method; Headers = $h; UseBasicParsing = $true; ContentType = "application/json" }
    if ($bodyFile) { $p["InFile"] = $bodyFile }
    try {
        $r = Invoke-WebRequest @p
        $code = [int]$r.StatusCode
        $body = $r.Content
    } catch {
        $code = [int]$_.Exception.Response.StatusCode
        $body = ""
    }
    Write-Host ("{0,-42} -> {1}" -f $name, $code)
    return $body
}

Write-Host "=== E2E through gateway ==="
Call "1  list orders, no token (expect 401)" GET "/api/orders" $null $null | Out-Null

$login = Call "2  login user (expect 200)" POST "/api/auth/login" $null "$tmp\login.json"
$token = ($login | ConvertFrom-Json).token

Call "3  list products, public (expect 200)" GET "/api/products" $null $null | Out-Null
Call "4  USER creates product (expect 403)" POST "/api/products" $token "$tmp\order.json" | Out-Null

$created = Call "5  create order (expect 201)" POST "/api/orders" $token "$tmp\order.json"
$id = ($created | ConvertFrom-Json).id

Call "6  my orders (expect 200)" GET "/api/orders" $token $null | Out-Null
Call "7  get order by id (expect 200)" GET "/api/orders/$id" $token $null | Out-Null
Call "8  cancel order (expect 200)" POST "/api/orders/$id/cancel" $token $null | Out-Null
Call "9  cancel again (expect 409)" POST "/api/orders/$id/cancel" $token $null | Out-Null
Call "10 missing order (expect 404)" GET "/api/orders/999999" $token $null | Out-Null
Call "11 quantity too high (expect 409)" POST "/api/orders" $token "$tmp\order100.json" | Out-Null

$other = Call "12 login other user (expect 200)" POST "/api/auth/login" $null "$tmp\other.json"
$otherToken = ($other | ConvertFrom-Json).token
Call "13 other user reads my order (expect 404)" GET "/api/orders/$id" $otherToken $null | Out-Null
Write-Host "=== done ==="