@echo off
setlocal enabledelayedexpansion

REM =========================
REM Config
REM =========================
set GATEWAY_BASE=http://localhost:8081
set DEVICE_ID=kiosk-001
set RAW_PATH=D:\\workspace\\image-pipeline\\app\\data\\swim.jpg

echo [concurrency] send 5 requests quickly (different idempotency keys)

for /l %%i in (1,1,5) do (
  set SID=sess_cc_%%i
  set IDEM=sess_cc_%%i#0#tpl_test
  set PAYLOAD_FILE=%TEMP%\gateway_cc_%%i.json

  REM 生成 payload 文件
  (
    echo {
    echo   "sessionId": "!SID!",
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
  ) > "!PAYLOAD_FILE!"

  REM 并发发请求，输出保存到 scripts\out_req%%i.json
  start "req%%i" /b cmd /c ^
    curl -s -X POST "%GATEWAY_BASE%/ai/v1/process" ^
      -H "Content-Type: application/json" ^
      -H "X-Device-Id: %DEVICE_ID%" ^
      -H "Idempotency-Key: !IDEM!" ^
      --data-binary "@!PAYLOAD_FILE!" ^
      ^> "scripts\out_req%%i.json"
)

timeout /t 3 /nobreak >nul

echo [concurrency] outputs saved to:
for /l %%i in (1,1,5) do (
  echo   scripts\out_req%%i.json
)

echo.
echo [concurrency] tip:
echo - If gateway.maxConcurrent=2, you should see some AI_BUSY in out_req*.json
echo - Successful ones contain previewUrl/finalUrl
echo.

endlocal
