# 项目 12：Prompt Injection 攻防实战 - API 接口文档

---

## 一、接口概览

| 模块 | 接口数 | 说明 |
|------|--------|------|
| **核心业务模块** | 5+ | CRUD、核心操作 |
| **配置管理模块** | 2 | 读取、更新 |
| **历史记录模块** | 2 | 查询、删除 |

**BasePath：** `/api/v1/promptinjection`

---

## 二、统一响应格式

### 2.1 成功响应

```json
{
    "code": 0,
    "message": "success",
    "data": { ... },
    "requestId": "req-uuid-123",
    "timestamp": 1720435200000
}
```

### 2.2 错误响应

```json
{
    "code": 40001,
    "message": "参数错误",
    "data": null,
    "requestId": "req-uuid-123",
    "timestamp": 1720435200000
}
```

### 2.3 错误码

| 错误码 | 说明 |
|--------|------|
| 0 | 成功 |
| 40001 | 参数错误 |
| 40002 | 缺少必需参数 |
| 40003 | 参数格式错误 |
| 40101 | 未认证 |
| 40102 | Token 已过期 |
| 40301 | 无权限访问 |
| 40401 | 资源不存在 |
| 42901 | 请求过于频繁 |
| 50001 | 服务器内部错误 |

---

## 三、核心业务接口

### 3.1 创建/提交请求

```
POST /api/v1/promptinjection/create
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 名称 |
| content | string | 是 | 内容 |
| params | object | 否 | 业务参数 |

**请求示例：**

```json
{
    "name": "示例",
    "content": "示例内容",
    "params": {}
}
```

**响应示例：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "id": 1,
        "uuid": "uuid-xxx",
        "name": "示例",
        "status": "PROCESSING"
    }
}
```

### 3.2 获取详情

```
GET /api/v1/promptinjection/{id}
```

**路径参数：**
- `id`：记录 UUID 或主键

**响应示例：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "id": 1,
        "uuid": "uuid-xxx",
        "name": "示例",
        "content": "...",
        "result": "...",
        "status": "SUCCESS",
        "createdAt": "2026-07-09T10:00:00",
        "updatedAt": "2026-07-09T10:00:00"
    }
}
```

### 3.3 查询列表

```
GET /api/v1/promptinjection/list
```

**查询参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | int | 否 | 页码，默认 1 |
| size | int | 否 | 每页大小，默认 20 |
| keyword | string | 否 | 搜索关键词 |
| status | string | 否 | 状态筛选 |

**响应示例：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "total": 100,
        "page": 1,
        "size": 20,
        "list": [
            {
                "id": 1,
                "name": "示例",
                "status": "SUCCESS",
                "createdAt": "2026-07-09T10:00:00"
            }
        ]
    }
}
```

### 3.4 更新/重新执行

```
PUT /api/v1/promptinjection/{id}
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 否 | 名称 |
| params | object | 否 | 业务参数 |

### 3.5 删除

```
DELETE /api/v1/promptinjection/{id}
```

**响应示例：**

```json
{
    "code": 0,
    "message": "删除成功",
    "data": null
}
```

---

## 四、配置管理接口

### 4.1 获取配置

```
GET /api/v1/promptinjection/config
```

**响应示例：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "model": "gpt-4o",
        "temperature": 0.7,
        "maxTokens": 2000
    }
}
```

### 4.2 更新配置

```
PUT /api/v1/promptinjection/config
```

**请求示例：**

```json
{
    "model": "gpt-4o",
    "temperature": 0.5,
    "maxTokens": 1000
}
```

---

## 五、历史记录接口

### 5.1 查询历史

```
GET /api/v1/promptinjection/history
```

**查询参数：**
- `startDate`：起始日期
- `endDate`：结束日期
- `limit`：返回条数

### 5.2 清空历史

```
DELETE /api/v1/promptinjection/history
```

---

## 六、统计接口

### 6.1 统计指标

```
GET /api/v1/promptinjection/stats
```

**响应示例：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "totalCount": 1000,
        "successCount": 950,
        "errorCount": 50,
        "successRate": 0.95,
        "avgLatencyMs": 1200
    }
}
```

---

## 七、接口认证

所有接口需要在 Header 中携带 JWT Token：

```
Authorization: Bearer <token>
```

无 Token 或 Token 无效返回 401。

---

## 八、限流规则

| 接口 | 限流策略 |
|------|----------|
| 核心业务接口 | 100 次/分钟/用户 |
| 列表查询 | 60 次/分钟/用户 |
| 统计接口 | 30 次/分钟/用户 |

---

## 九、SDK 示例

### Java

```java
@PostMapping("//api/v1/promptinjection/create")
public Result<CreateResponse> create(@RequestBody CreateRequest request) {
    return Result.success(service.create(request));
}
```

### JavaScript

```javascript
axios.post('/api/v1/promptinjection/create', {
    name: '示例',
    content: '示例内容'
}).then(res => {
    console.log(res.data);
});
```
