# Backend

## 启动条件

- JDK 17+
- Maven 3.9+
- MySQL 8+

## 配置文件

- [application.yml](/Users/ccl/Desktop/前端/AI知识库平台/backend/src/main/resources/application.yml)
- [application-dev.yml](/Users/ccl/Desktop/前端/AI知识库平台/backend/src/main/resources/application-dev.yml)

重点配置：

- 数据库连接
- JWT 密钥
- 上传目录
- LLM provider / baseUrl / model / apiKey

## 主要模块

- `controller`: REST 与 SSE 接口
- `service`: 业务接口
- `service.impl`: 认证、会话、文档、检索、聊天实现
- `entity`: JPA 实体
- `repository`: 数据访问
- `security`: JWT 鉴权
- `config`: 配置、CORS、初始化数据

## API 清单

- `POST /api/auth/login`
- `GET /api/auth/me`
- `PUT /api/auth/profile`
- `GET /api/conversations`
- `POST /api/conversations`
- `PUT /api/conversations/{id}`
- `DELETE /api/conversations/{id}`
- `GET /api/conversations/{id}/messages`
- `POST /api/chat/send`
- `POST /api/messages/{id}/regenerate`
- `PUT /api/messages/{id}/feedback`
- `GET /api/documents`
- `POST /api/documents/upload`
- `GET /api/documents/{id}`
- `DELETE /api/documents/{id}`
- `GET /api/dashboard/overview`
- `GET /api/dashboard/announcements`
- `GET /api/system/models`
- `GET /api/system/recommended-questions`
- `GET /api/system/prompt-templates`
