# API Test Script - run from project root: .\test-api.ps1
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$base = "http://localhost:8082"
$report = @()
$report += "========== API Test Report =========="
$report += "Time: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
$report += ""

# 1. debug count
$report += "[1] GET /api/debug/count"
try {
    $r = Invoke-RestMethod -Uri "$base/api/debug/count" -Method GET
    $report += "  mainTableCount=$($r.mainTableCount), $($r.message)"
} catch {
    $report += "  Error: $($_.Exception.Message)"
}
$report += ""

# 2. qa empty
$report += "[2] POST /api/qa question=''"
try {
    $r = Invoke-RestMethod -Uri "$base/api/qa" -Method POST -ContentType "application/json; charset=utf-8" -Body '{"question":""}'
    $report += "  Count: $($r.Count)"
} catch {
    $report += "  Error: $($_.Exception.Message)"
}
$report += ""

# 3. qa keyword (Chinese via UTF8)
$report += "[3] POST /api/qa question=keyword"
try {
    $q = [System.Net.WebUtility]::UrlDecode("%E6%96%B9%E4%BD%8D%E6%8C%87%E7%A4%BA")
    $body = "{`"question`":`"$q`"}"
    $r = Invoke-RestMethod -Uri "$base/api/qa" -Method POST -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($body))
    $report += "  Count: $($r.Count)"
} catch {
    $report += "  Error: $($_.Exception.Message)"
}
$report += ""

# 4. list
$report += "[4] GET /api/list"
try {
    $r = Invoke-RestMethod -Uri "$base/api/list" -Method GET
    $report += "  Count: $($r.Count)"
} catch {
    $report += "  Error: $($_.Exception.Message)"
}
$report += ""
$report += "========== End =========="

$text = $report -join "`r`n"
$outPath = Join-Path (Get-Location) "test-report.txt"
$text | Out-File -FilePath $outPath -Encoding UTF8
Write-Host $text
Write-Host "Report: $outPath"
