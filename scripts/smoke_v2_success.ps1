<# 
  smoke_v2_success.ps1
  调用 /ai/v2/process，验证正常成功场景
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

Write-Host '=== smoke_v2_success ===' -ForegroundColor Cyan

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
  $resp = Invoke-RestMethod -Uri ($gatewayUrl + '/ai/v2/process') `
    -Method POST -ContentType 'application/json' -Body $body `
    -Headers @{ 'X-Device-Id' = 'kiosk-001' }

  Write-Host ('ok           : ' + $resp.ok)
  Write-Host ('requestId    : ' + $resp.requestId)
  Write-Host ('previewUrl   : ' + $resp.previewUrl)
  Write-Host ('finalUrl     : ' + $resp.finalUrl)

  if (-not $resp.ok) {
    Write-Host 'ERROR: v2 process failed' -ForegroundColor Red
    if ($resp.error) {
      Write-Host ('error.code   : ' + $resp.error.code)
      Write-Host ('error.message: ' + $resp.error.message)
    }
    exit 1
  }
}
catch {
  Write-Host ('EXCEPTION: ' + $_) -ForegroundColor Red
  exit 1
}

exit 0

