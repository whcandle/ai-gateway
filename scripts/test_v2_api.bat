@echo off
REM 测试 V2 API 接口
REM 使用方法：先启动服务，然后运行此脚本

echo Testing /ai/v2/process endpoint...
echo.

curl -X POST http://localhost:8081/ai/v2/process ^
  -H "Content-Type: application/json" ^
  -H "X-Device-Id: kiosk-001" ^
  -H "Idempotency-Key: test_key_001" ^
  -d "{\"sessionId\":\"test_session_001\",\"attemptIndex\":0,\"templateCode\":\"tpl_001\",\"versionSemver\":\"0.1.0\",\"downloadUrl\":\"http://example.com/template.zip\",\"checksumSha256\":\"dummy_checksum\",\"rawPath\":\"D:/path/to/raw/image.jpg\"}"

echo.
echo.
echo Expected: ok=true, requestId=debug, meta.notes[0].code=V2_STUB
