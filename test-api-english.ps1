# Test backend API PowerShell script

$testQuestions = @(
    "Golden Summit Gathering Point",
    "Toilet, No Smoking, No Littering",
    "Upgrading, Temporarily Closed",
    "Wudang Mountain Scenic Area Self-Guided Tour System",
    "Going to the mountain pass, 20 meters ahead",
    "Taizi Slope Scenic Spot, 20 meters ahead then turn right to go upstairs",
    "Tourist drop-off",
    "Wild animals are dangerous, do not approach or chase",
    "Service starts from the heart, Dedication, Fraternity, Mutual Aid, Progress",
    "Civilized tourism: No smoking, no taking shortcuts",
    "Taizi Slope Scenic Spot Mountain Gate (Downhill)"
)

$baseUrl = "http://localhost:8082/api/qa"

Write-Host "Starting backend API response test..." -ForegroundColor Green

foreach ($question in $testQuestions) {
    Write-Host "`nTest question: $question" -ForegroundColor Cyan
    
    try {
        $body = @{ question = $question } | ConvertTo-Json
        $response = Invoke-WebRequest -Uri $baseUrl -Method POST -Headers @{"Content-Type"="application/json"} -Body $body
        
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
    
    # Delay to avoid too frequent requests
    Start-Sleep -Milliseconds 500
}

Write-Host "`nTest completed!" -ForegroundColor Green