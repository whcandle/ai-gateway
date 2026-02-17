<# 
  smoke_v2_error_checksum.ps1
  故意传错 checksum，验证网关 / pipeline 的错误处理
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

$rawPath = $env:RAW_PATH
if ([string]::IsNullOrWhiteSpace($rawPath)) { $rawPath = 'D:/AICreama/imagePipeLineTmp/test.jpg' }

$badChecksum = '0000000000000000000000000000000000000000000000000000000000000000'

Write-Host '=== smoke_v2_error_checksum ===' -ForegroundColor Cyan

$body = @{
  sessionId     = 's1'
  attemptIndex  = 0
  templateCode  = $templateCode
  versionSemver = $versionSemver
  downloadUrl   = $downloadUrl
  checksumSha256 = $badChecksum
  rawPath       = $rawPath
} | ConvertTo-Json -Compress

try {
  $resp = Invoke-RestMethod -Uri ($gatewayUrl + '/ai/v2/process') `
    -Method POST -ContentType 'application/json' -Body $body `
    -Headers @{ 'X-Device-Id' = 'kiosk-001' }

  Write-Host ('ok         : ' + $resp.ok)

  if ($resp.ok) {
    Write-Host 'ERROR: expected failure due to bad checksum, but ok=true' -ForegroundColor Red
    exit 1
  }

  if ($resp.error) {
    Write-Host ('error.code   : ' + $resp.error.code)
    Write-Host ('error.message: ' + $resp.error.message)
  }
  else {
    Write-Host 'ERROR: ok=false but no error body returned' -ForegroundColor Red
    exit 1
  }
}
catch {
  Write-Host ('EXCEPTION: ' + $_) -ForegroundColor Red
  exit 1
}

exit 0

