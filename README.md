# AI 面试辅助系统

帮助求职者在面试过程中获得实时的智能回答建议。

## 功能

- 实时语音识别 — 将面试官提问转换为文字
- AI 智能回答 — 基于简历和公司信息生成回答建议（支持 SSE 流式）
- 简历管理 — PDF 上传和内容自动解析
- 公司信息管理 — 保存目标公司背景信息
- 面试记录 — 完整的问答历史回顾
- 用户认证 — JWT 令牌认证

## 技术栈

| 端   | 技术                                                 |
| ---- | ---------------------------------------------------- |
| 前端 | Vue 3 + TypeScript + Element Plus + Pinia + Vite     |
| 后端 | Spring Boot 3 + Spring Security + JPA + MySQL + JWT  |
| AI   | OpenAI GPT-4o-mini / DeepSeek-V3 / Groq Llama 3     |
| ASR  | OpenAI Whisper / Groq Whisper                        |

## 快速开始

### 1. 数据库

```bash
mysql -u root -p -e "CREATE DATABASE ai_interview DEFAULT CHARSET utf8mb4;"
```

### 2. 后端

```bash
cd backend
# 配置环境变量（可选，修改 application.yml 中的默认值）
export MYSQL_PASSWORD=your_password
export JWT_SECRET=your_secret_key
export OPENAI_API_KEY=sk-xxx

mvn spring-boot:run
# 服务运行在 http://localhost:8080
```

### 3. 前端

```bash
cd frontend
npm install
npm run dev
# 访问 http://localhost:5173
```

## 项目结构

```
├── frontend/          # Vue 3 前端
│   └── src/
│       ├── pages/     # 8 个页面组件
│       ├── services/  # API 服务
│       ├── stores/    # Pinia 状态管理
│       ├── composables/ # 组合式函数
│       └── types/     # TypeScript 类型
├── backend/           # Spring Boot 后端
│   └── src/main/java/com/aiinterview/
│       ├── controller/  # REST 控制器
│       ├── service/     # 业务逻辑
│       ├── repository/  # 数据访问
│       ├── entity/      # JPA 实体
│       └── dto/         # 数据传输对象
└── docs/              # 开发文档
```

## 详细文档

参见 [完整开发指南](docs/AI_Interview_Assistant_Development_Guide.md)
