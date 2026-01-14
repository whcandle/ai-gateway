@echo off
setlocal enabledelayedexpansion

REM =========================
REM Config
REM =========================
set GATEWAY_BASE=http://localhost:8081
set DEVICE_ID=kiosk-001

REM raw 图片路径（注意：这里在 JSON 中要用 \\）
set RAW_PATH=D:\\workspace\\image-pipeline\\app\\data\\swim.jpg

REM 临时 payload 文件
set PAYLOAD_FILE=%TEMP%\gateway_smoke_payload.json

echo [smoke] 1) gateway health
curl %GATEWAY_BASE%/ai/v1/health
echo.
echo.

echo [smoke] 2) write payload to %PAYLOAD_FILE%
(
  echo {
  echo   "sessionId": "sess_smoke_001",
  echo   "attemptIndex": 0,
  echo   "templateId": "tpl_test",
  echo   "rawPath": "%RAW_PATH%",
  echo   "template": {
  echo     "templateId": "tpl_test",
  echo     "outputWidth": 1800,
  echo     "outputHeight": 1200,
  echo     "backgroundPath": "D:\\workspace\\image-pipeline\\app\\data\\bg_missing.jpg",
  echo     "overlayPath": "D:\\workspace\\image-pipeline\\app\\data\\overlay_missing.png",
  echo     "safeArea": { "x": 0.1, "y": 0.1, "w": 0.8, "h": 0.8 },
  echo     "cropMode": "FILL"
  echo   },
  echo   "options": {
  echo     "bgMode": "STATIC",
  echo     "segmentation": "AUTO",
  echo     "featherPx": 6,
  echo     "strength": 0.6
  echo   },
  echo   "output": { "previewWidth": 900, "finalWidth": 1800 }
  echo }
) > "%PAYLOAD_FILE%"

echo [smoke] 3) gateway process (payload file)
curl -X POST "%GATEWAY_BASE%/ai/v1/process" ^
  -H "Content-Type: application/json" ^
  -H "X-Device-Id: %DEVICE_ID%" ^
  -H "Idempotency-Key: sess_smoke_001#0#tpl_test" ^
  --data-binary "@%PAYLOAD_FILE%"

echo.
echo.
echo [smoke] done.
echo If ok=true, open previewUrl/finalUrl from response.
echo.

endlocal
