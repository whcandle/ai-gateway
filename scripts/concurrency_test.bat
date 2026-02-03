@echo off
setlocal enabledelayedexpansion

REM =========================
REM Config
REM =========================
set "GATEWAY_BASE=http://localhost:8081"
set "DEVICE_ID=kiosk-001"

REM 关键：JSON 里不要用 D:\xxx 这种单反斜杠，会触发 \w 这类非法转义
REM 推荐用 / 写法（Windows/Java/Python 都能正常识别）
set "RAW_PATH_JSON=D:/workspace/image-pipeline/app/data/swim.jpg"
set "BG_PATH_JSON=D:/workspace/image-pipeline/app/data/bg.jpg"
set "OVERLAY_PATH_JSON=D:/workspace/image-pipeline/app/data/overlay.png"

REM 脚本目录（保证无论从哪里运行都对）
set "BASE=%~dp0"
REM 输出目录：scripts\out\
set "OUT_DIR=%BASE%out"
if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"

echo [concurrency] send 5 requests quickly (different idempotency keys)
echo [concurrency] out dir: %OUT_DIR%

for /l %%i in (1,1,5) do (
  set "SID=sess_cc_%%i"
  set "IDEM=sess_cc_%%i#0#tpl_test"
  set "PAYLOAD_FILE=%TEMP%\gateway_cc_%%i.json"

  REM 生成 payload 文件（注意：路径全部用 /，避免 JSON 转义问题）
  (
    echo {
    echo   "sessionId": "!SID!",
    echo   "attemptIndex": 0,
    echo   "templateId": "tpl_test",
    echo   "rawPath": "!RAW_PATH_JSON!",
    echo   "template": {
    echo     "templateId": "tpl_test",
    echo     "outputWidth": 1800,
    echo     "outputHeight": 1200,
    echo     "backgroundPath": "!BG_PATH_JSON!",
    echo     "overlayPath": "!OVERLAY_PATH_JSON!",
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

  REM 并发发请求，输出保存到 scripts\out\out_req%%i.json
  start "req%%i" /b cmd /c ^
    curl -s -X POST "%GATEWAY_BASE%/ai/v1/process" ^
      -H "Content-Type: application/json" ^
      -H "X-Device-Id: %DEVICE_ID%" ^
      -H "Idempotency-Key: !IDEM!" ^
      --data-binary "@!PAYLOAD_FILE!" ^
      ^> "%OUT_DIR%\out_req%%i.json"
)

timeout /t 3 /nobreak >nul

echo [concurrency] outputs saved to:
for /l %%i in (1,1,5) do (
  echo   %OUT_DIR%\out_req%%i.json
)

echo.
echo [concurrency] tip:
echo - If gateway.maxConcurrent=2, you should see some AI_BUSY in out_req*.json
echo - Successful ones contain previewUrl/finalUrl
echo.

endlocal
