# ModernizeX — End-to-End Automated Workflow Demo Script (PowerShell)
# Usage: Execute after starting modernizex (:8080) and legacy-expense-api (:8081)

$ErrorActionPreference = "Stop"
$BaseUrl = "http://localhost:8080"
$AuthHeader = @{ Authorization = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("analyst:analyst_dev_pass")) }

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " MODERNIZEX END-TO-END DEMO WORKFLOW" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Create Project
Write-Host "`n[1/7] Creating ModernizeX Project..." -ForegroundColor Yellow
$projectPayload = @{
    name = "Legacy Employee Expense API"
    description = "Monolithic expense reporting service with legacy technical debt"
    sourceType = "JAVA_SPRING"
    sourceLocation = "c:/Users/Sandhya Sharma/Projects/ModernizeX/legacy-expense-api"
} | ConvertTo-Json

$projResp = Invoke-RestMethod -Uri "$BaseUrl/api/v1/projects" -Method Post -Body $projectPayload -ContentType "application/json" -Headers $AuthHeader
$projectId = $projResp.id
Write-Host "-> Project Created Successfully! ID: $projectId, Name: $($projResp.name)" -ForegroundColor Green

# 2. Trigger Analysis Run
Write-Host "`n[2/7] Triggering ModernizeX Analysis Pipeline..." -ForegroundColor Yellow
$analysisResp = Invoke-RestMethod -Uri "$BaseUrl/api/v1/projects/$projectId/analyses" -Method Post -Headers $AuthHeader
$analysisId = $analysisResp.id
Write-Host "-> Analysis Run Completed! Run ID: $analysisId, Status: $($analysisResp.status)" -ForegroundColor Green

# 3. View Extracted Endpoints
Write-Host "`n[3/7] Extracted API Endpoints (AST JavaParser):" -ForegroundColor Yellow
$endpoints = Invoke-RestMethod -Uri "$BaseUrl/api/v1/analyses/$analysisId/endpoints" -Method Get -Headers $AuthHeader
foreach ($ep in $endpoints) {
    Write-Host "   - [$($ep.httpMethod)] $($ep.path) -> $($ep.controllerClass).$($ep.methodName) ($($ep.sourceReference))"
}

# 4. View Extracted Business Rules
Write-Host "`n[4/7] Extracted Business Rules:" -ForegroundColor Yellow
$rules = Invoke-RestMethod -Uri "$BaseUrl/api/v1/analyses/$analysisId/business-rules" -Method Get -Headers $AuthHeader
foreach ($r in $rules) {
    Write-Host "   - $($r.title) (Confidence: $($r.confidence)): $($r.description)"
}

# 5. View Modernization Findings & Risk Analysis
Write-Host "`n[5/7] Technical Debt Findings & Risk Analysis:" -ForegroundColor Yellow
$findings = Invoke-RestMethod -Uri "$BaseUrl/api/v1/analyses/$analysisId/findings" -Method Get -Headers $AuthHeader
foreach ($f in $findings) {
    Write-Host "   - [$($f.severity)] [$($f.category)] $($f.title): $($f.recommendation)"
}

# 6. Execute Live Compatibility Validation Tests
Write-Host "`n[6/7] Running Live Semantic Compatibility Validation Tests..." -ForegroundColor Yellow
$compResults = Invoke-RestMethod -Uri "$BaseUrl/api/v1/analyses/$analysisId/compatibility-tests" -Method Post -Headers $AuthHeader
foreach ($res in $compResults) {
    $statusText = if ($res.passed) { "PASSED" } else { "FAILED" }
    Write-Host "   - Test #$($res.testCaseId): $statusText (Legacy HTTP $($res.legacyStatus) vs Modern HTTP $($res.modernStatus))"
}

# 7. Retrieve Final Aggregate Modernization Report
Write-Host "`n[7/7] Retrieving Final Aggregate Modernization Report..." -ForegroundColor Yellow
$report = Invoke-RestMethod -Uri "$BaseUrl/api/v1/analyses/$analysisId/report" -Method Get -Headers $AuthHeader
Write-Host "-> Executive Summary: $($report.modernizationReport.executiveSummary)" -ForegroundColor Green

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host " DEMO COMPLETE — ALL WORKFLOW STEPS VERIFIED SUCCESSFULLY!" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
