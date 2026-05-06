# Test backend API PowerShell script

$testQuestions = @(
    "金顶聚缘终点",
    "卫生间"
)

$baseUrl = "http://localhost:8082/api/qa"

Write-Host "Starting backend API response test..." -ForegroundColor Green

foreach ($question in $testQuestions) {
    Write-Host "`nTest question: $question" -ForegroundColor Cyan
    
    try {
        $body = @{ question = $question } | ConvertTo-Json
        $response = Invoke-WebRequest -Uri $baseUrl -Method POST -Headers @{"Content-Type"="application/json"} -Body $body -UseBasicParsing
        
        if ($response.StatusCode -eq 200) {
            $data = $response.Content | ConvertFrom-Json
            Write-Host "Response status: Success" -ForegroundColor Green
            Write-Host "Returned results count: $($data.Length)"
            Write-Host "Returned data: $($response.Content)"
        } else {
            Write-Host "Response status: Failed ($($response.StatusCode))" -ForegroundColor Red
        }
    } catch {
        Write-Host "Test failed: $($_.Exception.Message)" -ForegroundColor Red
    }
}

# Test list all endpoint
Write-Host "`nTesting /api/list endpoint..." -ForegroundColor Cyan
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8082/api/list" -Method GET -UseBasicParsing
    if ($response.StatusCode -eq 200) {
        $data = $response.Content | ConvertFrom-Json
        Write-Host "Response status: Success" -ForegroundColor Green
        Write-Host "Total records: $($data.Length)"
        Write-Host "First 3 records: $($response.Content.Substring(0, [Math]::Min(500, $response.Content.Length)))..."
    } else {
        Write-Host "Response status: Failed ($($response.StatusCode))" -ForegroundColor Red
    }
} catch {
    Write-Host "Test failed: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host "`nTest completed!" -ForegroundColor Green