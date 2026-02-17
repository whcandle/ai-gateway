<# 
  smoke_files_proxy.ps1
  1) 调用 /ai/v2/process 成功拿到 finalUrl
  2) 请求该 finalUrl，验证网关 /files 代理返回 Content-Type=image/*
#>

param()

$ErrorActionPreference = 'Stop'

$gatewayUrl = $env:GATEWAY_URL
if ([string]::IsNullOrWhiteSpace($gatewayUrl)) { $gatewayUrl = 'http://localhost:8081' }

$templateCode = $env:TEMPLATE_CODE
if ([string]::IsNullOrWhiteSpace($templateCode)) { $templateCode = 'tpl_002' }

$versionSemver = $env:VERSION_SEMVER
if ([string]::IsNullOrWhiteSpace($versionSemver)) { $versionSemver = '0.1.2' }

$downloadUrl = $env:DOWNLOAD_URL
if ([string]::IsNullOrWhiteSpace($downloadUrl)) { $downloadUrl = 'http://127.0.0.1:9000/tpl_002_v0.1.2.zip' }

$checksum = $env:CHECKSUM_SHA256
if ([string]::IsNullOrWhiteSpace($checksum)) { $checksum = 'f909e74b3432be726507abd70f794d2259f3ab199ef609557d45ade377b6f126' }

$rawPath = $env:RAW_PATH
if ([string]::IsNullOrWhiteSpace($rawPath)) { $rawPath = 'D:/AICreama/imagePipeLineTmp/test.jpg' }

Write-Host '=== smoke_files_proxy ===' -ForegroundColor Cyan

$body = @{
  sessionId     = 's1'
  attemptIndex  = 0
  templateCode  = $templateCode
  versionSemver = $versionSemver
  downloadUrl   = $downloadUrl
  checksumSha256 = $checksum
  rawPath       = $rawPath
} | ConvertTo-Json -Compress

try {
  Write-Host '[1/2] Calling /ai/v2/process ...' -ForegroundColor Yellow

  $resp = Invoke-RestMethod -Uri ($gatewayUrl + '/ai/v2/process') `
    -Method POST -ContentType 'application/json' -Body $body `
    -Headers @{ 'X-Device-Id' = 'kiosk-001' }

  if (-not $resp.ok) {
    Write-Host 'ERROR: v2 process failed, cannot test files proxy' -ForegroundColor Red
    if ($resp.error) {
      Write-Host ('error.code   : ' + $resp.error.code)
      Write-Host ('error.message: ' + $resp.error.message)
    }
    exit 1
  }

  $finalUrl = [string]$resp.finalUrl
  if ([string]::IsNullOrWhiteSpace($finalUrl)) {
    Write-Host 'ERROR: finalUrl is empty' -ForegroundColor Red
    exit 1
  }

  Write-Host ('finalUrl from v2: ' + $finalUrl)

  if (-not $finalUrl.StartsWith('http')) {
    # 相对路径时拼上 gatewayUrl
    if (-not $finalUrl.StartsWith('/')) { $finalUrl = '/' + $finalUrl }
    $finalUrl = $gatewayUrl + $finalUrl
  }

  Write-Host ('[2/2] Requesting finalUrl via gateway: ' + $finalUrl) -ForegroundColor Yellow

  $fileResp = Invoke-WebRequest -Uri $finalUrl -Method GET
  $ct = [string]$fileResp.Headers['Content-Type']

  Write-Host ('Content-Type: ' + $ct)

  if ($ct -and $ct.StartsWith('image/')) {
    Write-Host 'OK: files proxy returns image content.' -ForegroundColor Green
    exit 0
  }
  else {
    Write-Host 'ERROR: expected image/* Content-Type from files proxy' -ForegroundColor Red
    exit 1
  }
}
catch {
  Write-Host ('EXCEPTION: ' + $_) -ForegroundColor Red
  exit 1
}


