# V2 API 测试指南

## 快速测试

### 方法 1: 使用 Maven 自动测试（推荐）

```bash
cd D:\workspace\ai-gateway

# 运行所有 V2 Controller 测试
mvn test -Dtest=AiV2ControllerTest

# 运行特定测试
mvn test -Dtest=AiV2ControllerTest#testProcessV2_ReturnsOk
```

### 方法 2: 使用 curl 手动测试

#### 1. 启动服务

```bash
cd D:\workspace\ai-gateway
mvn spring-boot:run
```

#### 2. 发送测试请求

```bash
curl -X POST http://localhost:8081/ai/v2/process \
  -H "Content-Type: application/json" \
  -H "X-Device-Id: kiosk-001" \
  -H "Idempotency-Key: test_key_001" \
  -d '{
    "sessionId": "test_session_001",
    "attemptIndex": 0,
    "templateCode": "tpl_001",
    "versionSemver": "0.1.0",
    "downloadUrl": "http://example.com/template.zip",
    "checksumSha256": "dummy_checksum",
    "rawPath": "D:/path/to/raw/image.jpg"
  }'
```

#### 3. 预期响应

```json
{
  "ok": true,
  "requestId": "debug",
  "previewUrl": "http://localhost:9002/files/preview/debug/preview.png",
  "finalUrl": "http://localhost:9002/files/final/debug/final.png",
  "meta": {
    "notes": [
      {
        "code": "V2_STUB",
        "message": "This is a stub response. V2 implementation is in progress.",
        "details": {
          "version": "v2",
          "status": "stub"
        }
      }
    ],
    "timing": {
      "totalMs": 0
    },
    "template": {
      "templateCode": "tpl_001",
      "versionSemver": "0.1.0"
    }
  },
  "error": null
}
```

### 方法 3: 使用 Windows 批处理脚本

```bash
cd D:\workspace\ai-gateway
scripts\test_v2_api.bat
```

## 测试用例说明

### 1. testProcessV2_ReturnsOk

**测试目标**: 验证成功响应

**断言**:
- 状态码 200
- `ok=true`
- `requestId="debug"`
- `previewUrl` 和 `finalUrl` 存在
- `meta.notes[0].code="V2_STUB"`

### 2. testProcessV2_ValidationError

**测试目标**: 验证请求校验

**断言**:
- 缺少必填字段时返回 400

### 3. testProcessV2_MissingDeviceId

**测试目标**: 验证请求头校验

**断言**:
- 缺少 `X-Device-Id` 时返回错误

## 验证清单

- [x] 路由 `/ai/v2/process` 存在
- [x] 请求体解析正常（AiV2ProcessRequest）
- [x] 返回 `ok=true`
- [x] `requestId="debug"`
- [x] `previewUrl` 和 `finalUrl` 为占位字符串
- [x] `meta.notes` 包含 `V2_STUB` note
- [x] v1 接口保持不变

## 注意事项

1. **占位实现**: 当前实现返回固定数据，不调用 pipeline 服务
2. **请求头**: `X-Device-Id` 是必填的
3. **幂等性**: `Idempotency-Key` 是可选的
4. **校验**: 使用 Jakarta Validation 进行字段校验
