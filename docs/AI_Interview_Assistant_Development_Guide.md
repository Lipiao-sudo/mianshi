# AI 面试辅助系统 — 完整开发指南

> **版本**: v1.0.0  
> **最后更新**: 2026-02-06  
> **状态**: 开发中

---

## 目录

1. [项目概述](#1-项目概述)
2. [技术架构](#2-技术架构)
3. [项目结构](#3-项目结构)
4. [环境搭建](#4-环境搭建)
5. [数据库设计](#5-数据库设计)
6. [API 接口规范](#6-api-接口规范)
7. [核心功能设计](#7-核心功能设计)
8. [前端开发规范](#8-前端开发规范)
9. [后端开发规范](#9-后端开发规范)
10. [安全设计](#10-安全设计)
11. [性能优化](#11-性能优化)
12. [开发任务清单](#12-开发任务清单)
13. [测试策略](#13-测试策略)
14. [部署方案](#14-部署方案)
15. [常见问题与调试](#15-常见问题与调试)
16. [快速命令参考](#16-快速命令参考)

---

## 1. 项目概述

### 1.1 产品定位

AI 面试辅助系统是一款帮助求职者在面试过程中获得**实时智能回答建议**的工具。系统通过语音识别捕获面试官的问题，结合用户的简历和目标公司信息，利用 AI 大模型生成高质量的回答建议。

### 1.2 核心功能

| 功能模块       | 描述                                         | 优先级 |
| -------------- | -------------------------------------------- | ------ |
| 用户认证       | 注册、登录、JWT 令牌管理                     | P0     |
| 实时语音识别   | 将面试官提问实时转换为文字                   | P0     |
| AI 智能回答    | 基于简历 + 公司信息生成个性化回答建议        | P0     |
| 简历管理       | PDF 上传、内容解析、多简历管理               | P1     |
| 公司信息管理   | 目标公司/岗位背景信息管理                    | P1     |
| 面试模式       | 整合录音、识别、AI 回答的一站式面试辅助界面  | P0     |
| 面试记录       | 保存完整的问答历史，支持回顾和导出           | P2     |
| 用户设置       | 个人资料、AI 模型偏好、语言设置              | P2     |

### 1.3 性能指标

| 指标             | 目标值       | 说明                             |
| ---------------- | ------------ | -------------------------------- |
| AI 回答延迟      | < 2 秒       | 首 token 延迟 < 500ms（流式）    |
| 语音识别延迟     | < 3 秒       | 5 秒音频片段处理时间             |
| 前端首屏加载     | < 2 秒       | 生产环境 gzip 后                 |
| API 响应时间     | < 200ms      | 非 AI 类接口                     |
| 并发用户支持     | 100+         | 单实例                           |

### 1.4 与原方案的优化说明

相比原始方案，本文档做了以下优化：

1. **新增 SSE 流式响应** — AI 回答采用 Server-Sent Events 流式输出，大幅降低用户感知延迟（首 token < 500ms）
2. **新增岗位描述字段** — `interview_sessions` 表新增 `job_title` 和 `job_description`，使 AI 回答更具针对性
3. **统一错误码体系** — 定义全局业务错误码，前端可根据错误码做精确处理
4. **新增数据库版本管理** — 引入 Flyway 做数据库迁移，避免手动执行 SQL
5. **完善安全设计** — 新增文件上传校验、API 限流、XSS 防护等安全措施
6. **新增 Docker 部署方案** — 提供 Docker Compose 一键启动开发环境
7. **补充测试策略** — 明确单元测试和接口测试的范围与工具

---

## 2. 技术架构

### 2.1 系统架构图

```
┌────────────────────────────────────────────────────────────┐
│                       客户端（浏览器）                       │
│  ┌──────────┐  ┌──────────┐  ┌───────────┐  ┌──────────┐  │
│  │ Vue 3 UI │  │ Pinia    │  │ Axios     │  │ Web      │  │
│  │ Element+ │  │ Store    │  │ HTTP      │  │ Audio API│  │
│  └────┬─────┘  └────┬─────┘  └─────┬─────┘  └────┬─────┘  │
│       └──────────────┴──────────────┴──────────────┘        │
└────────────────────────────┬───────────────────────────────┘
                             │ HTTP / SSE
                             ▼
┌────────────────────────────────────────────────────────────┐
│                   Spring Boot 后端                          │
│  ┌──────────┐  ┌──────────┐  ┌───────────┐  ┌──────────┐  │
│  │Controller│→ │ Service  │→ │Repository │→ │ MySQL    │  │
│  │   层     │  │   层     │  │   层      │  │ 数据库   │  │
│  └──────────┘  └────┬─────┘  └───────────┘  └──────────┘  │
│                     │                                       │
│           ┌─────────┴──────────┐                            │
│           ▼                    ▼                             │
│  ┌──────────────┐    ┌──────────────┐                      │
│  │  AI 服务     │    │  ASR 服务    │                      │
│  │ (OpenAI/     │    │ (Whisper/    │                      │
│  │  DeepSeek/   │    │  Groq)       │                      │
│  │  Groq)       │    │              │                      │
│  └──────────────┘    └──────────────┘                      │
└────────────────────────────────────────────────────────────┘
```

### 2.2 技术栈详情

#### 前端

| 技术          | 版本    | 用途               |
| ------------- | ------- | ------------------ |
| Vue 3         | 3.4+    | 前端框架           |
| Vite          | 5.x     | 构建工具           |
| TypeScript    | 5.x     | 类型系统           |
| Element Plus  | 2.x     | UI 组件库          |
| Pinia         | 2.x     | 状态管理           |
| Vue Router    | 4.x     | 路由管理           |
| Axios         | 1.x     | HTTP 客户端        |
| Tailwind CSS  | 3.x     | 原子化 CSS（可选） |

#### 后端

| 技术             | 版本    | 用途               |
| ---------------- | ------- | ------------------ |
| Spring Boot      | 3.2+    | 后端框架           |
| Spring Security  | 6.x     | 安全认证           |
| Spring Data JPA  | 3.x     | ORM / 数据访问     |
| MySQL            | 8.0+    | 关系型数据库       |
| Flyway           | 10.x   | 数据库版本管理     |
| Apache PDFBox    | 3.x     | PDF 内容解析       |
| OkHttp           | 4.x     | HTTP 客户端        |
| JJWT             | 0.12+   | JWT 令牌处理       |
| Lombok           | 1.18+   | 代码简化           |

#### 外部服务

| 服务             | 提供商                     | 说明                           |
| ---------------- | -------------------------- | ------------------------------ |
| AI 对话（付费）  | OpenAI GPT-4o-mini         | 推荐，性价比高                 |
| AI 对话（付费）  | DeepSeek-V3                | 中文能力强                     |
| AI 对话（免费）  | Groq Llama 3               | 免费，速度最快                 |
| 语音识别（付费） | OpenAI Whisper API         | 精度高，支持多语言             |
| 语音识别（免费） | Groq Whisper               | 免费，速度快                   |

### 2.3 数据流

```
面试模式完整数据流：

1. 用户点击"开始录音"
   → 浏览器 Web Audio API 录制麦克风音频
   
2. 用户点击"停止录音"（或自动 VAD 检测静音）
   → 前端将音频 Blob 转为 WAV/WebM 格式
   → POST /api/v1/interviews/transcribe 上传音频

3. 后端接收音频
   → 调用 Whisper API 进行语音识别
   → 返回识别文字给前端

4. 前端显示识别文字，自动或手动触发 AI 回答
   → POST /api/v1/interviews/ask（或 SSE 流式接口）

5. 后端构建 Prompt（简历 + 公司信息 + 问题）
   → 调用 AI 模型 API
   → 流式返回回答文本（SSE）

6. 前端逐字显示 AI 回答（打字机效果）

7. 问答记录自动保存到 interview_questions 表
```

---

## 3. 项目结构

```
ai-interview-project/
│
├── frontend/                          # Vue 3 前端应用
│   ├── public/                        # 静态资源
│   │   └── favicon.ico
│   ├── src/
│   │   ├── assets/                    # 图片、字体等资源
│   │   ├── components/                # 可复用组件
│   │   │   ├── AudioRecorder.vue      # 录音组件
│   │   │   ├── MarkdownRenderer.vue   # Markdown 渲染
│   │   │   ├── AppHeader.vue          # 顶部导航栏
│   │   │   └── AppSidebar.vue         # 侧边栏
│   │   ├── pages/                     # 页面组件
│   │   │   ├── Login.vue              # ✅ 登录页
│   │   │   ├── Register.vue           # ✅ 注册页
│   │   │   ├── Dashboard.vue          # ✅ 仪表盘
│   │   │   ├── InterviewMode.vue      # ✅ 面试模式（核心）
│   │   │   ├── ResumeManagement.vue   # 📋 简历管理
│   │   │   ├── CompanyManagement.vue  # 📋 公司管理
│   │   │   ├── InterviewHistory.vue   # 📋 面试记录
│   │   │   └── UserProfile.vue        # 📋 个人设置
│   │   ├── stores/                    # Pinia 状态管理
│   │   │   ├── authStore.ts           # ✅ 认证状态
│   │   │   ├── resumeStore.ts         # 📋 简历状态
│   │   │   ├── companyStore.ts        # 📋 公司状态
│   │   │   └── interviewStore.ts      # 📋 面试状态
│   │   ├── services/                  # API 服务层
│   │   │   ├── authService.ts         # ✅ 认证服务
│   │   │   ├── resumeService.ts       # 📋 简历服务
│   │   │   ├── companyService.ts      # 📋 公司服务
│   │   │   └── interviewService.ts    # 📋 面试服务
│   │   ├── composables/               # 组合式函数（Hooks）
│   │   │   ├── useAudioRecorder.ts    # 📋 录音 Hook
│   │   │   └── useSSE.ts             # 📋 SSE 流式响应 Hook
│   │   ├── types/                     # TypeScript 类型定义
│   │   │   └── index.ts               # 📋 全局类型
│   │   ├── utils/                     # 工具函数
│   │   │   └── http.ts                # ✅ Axios 封装
│   │   ├── router/                    # 路由配置
│   │   │   └── index.ts               # ✅ 路由定义
│   │   ├── App.vue                    # ✅ 根组件
│   │   ├── main.ts                    # ✅ 入口文件
│   │   └── style.css                  # ✅ 全局样式
│   ├── index.html                     # ✅ HTML 入口
│   ├── package.json                   # ✅ 依赖配置
│   ├── vite.config.ts                 # ✅ Vite 配置
│   ├── tsconfig.json                  # ✅ TS 配置
│   ├── .env                           # 环境变量（开发）
│   ├── .env.production                # 环境变量（生产）
│   └── .gitignore                     # ✅ Git 忽略
│
├── backend/                           # Spring Boot 后端应用
│   ├── src/main/java/com/aiinterview/
│   │   ├── entity/                    # JPA 实体类
│   │   │   ├── User.java             # ✅ 用户实体
│   │   │   ├── Resume.java           # ✅ 简历实体
│   │   │   ├── Company.java          # 📋 公司实体
│   │   │   ├── InterviewSession.java # ✅ 面试会话实体
│   │   │   └── InterviewQuestion.java# 📋 问答记录实体
│   │   ├── repository/                # 数据访问层
│   │   │   ├── UserRepository.java    # ✅ 用户 DAO
│   │   │   ├── ResumeRepository.java  # 📋 简历 DAO
│   │   │   ├── CompanyRepository.java # 📋 公司 DAO
│   │   │   ├── InterviewSessionRepository.java  # 📋 会话 DAO
│   │   │   └── InterviewQuestionRepository.java # 📋 问答 DAO
│   │   ├── service/                   # 业务逻辑层
│   │   │   ├── AuthService.java       # ✅ 认证服务
│   │   │   ├── AIService.java         # ✅ AI 服务（需完善）
│   │   │   ├── ASRService.java        # ✅ 语音识别服务（需完善）
│   │   │   ├── PDFParserService.java  # ✅ PDF 解析服务
│   │   │   ├── ResumeService.java     # 📋 简历业务
│   │   │   ├── CompanyService.java    # 📋 公司业务
│   │   │   └── InterviewService.java  # 📋 面试业务
│   │   ├── controller/                # REST 控制器
│   │   │   ├── AuthController.java    # ✅ 认证接口
│   │   │   ├── ResumeController.java  # 📋 简历接口
│   │   │   ├── CompanyController.java # 📋 公司接口
│   │   │   └── InterviewController.java # 📋 面试接口
│   │   ├── dto/                       # 数据传输对象
│   │   │   ├── LoginRequest.java      # ✅ 登录请求
│   │   │   ├── RegisterRequest.java   # 📋 注册请求
│   │   │   ├── ResumeDTO.java         # 📋 简历 DTO
│   │   │   ├── CompanyDTO.java        # 📋 公司 DTO
│   │   │   ├── AIAnswerRequest.java   # 📋 AI 回答请求
│   │   │   └── TranscribeResponse.java# 📋 识别结果
│   │   ├── util/                      # 工具类
│   │   │   ├── ApiResponse.java       # ✅ 统一响应
│   │   │   └── JwtTokenProvider.java  # ✅ JWT 工具
│   │   ├── config/                    # 配置类
│   │   │   ├── SecurityConfig.java    # ✅ 安全配置
│   │   │   ├── WebConfig.java         # 📋 Web 配置（CORS）
│   │   │   └── AIConfig.java          # 📋 AI 服务配置
│   │   ├── exception/                 # 异常处理
│   │   │   ├── GlobalExceptionHandler.java # ✅ 全局异常
│   │   │   └── BusinessException.java      # 📋 业务异常
│   │   └── Application.java          # ✅ 启动类
│   ├── src/main/resources/
│   │   ├── application.yml            # ✅ 主配置
│   │   ├── application-dev.yml        # 📋 开发环境配置
│   │   ├── application-prod.yml       # 📋 生产环境配置
│   │   └── db/migration/              # 📋 Flyway 迁移脚本
│   │       ├── V1__create_users.sql
│   │       ├── V2__create_resumes.sql
│   │       ├── V3__create_companies.sql
│   │       ├── V4__create_interview_sessions.sql
│   │       └── V5__create_interview_questions.sql
│   ├── pom.xml                        # ✅ Maven 配置
│   └── .gitignore                     # ✅ Git 忽略
│
├── docs/                              # 项目文档
│   └── AI_Interview_Assistant_Development_Guide.md  # 本文档
│
├── docker-compose.yml                 # 📋 Docker 编排
├── .gitignore                         # 项目根忽略文件
└── README.md                          # 项目说明
```

> 图例：✅ = 已完成 | 📋 = 待开发

---

## 4. 环境搭建

### 4.1 前置要求

| 工具     | 版本要求 | 下载地址                                       |
| -------- | -------- | ---------------------------------------------- |
| Node.js  | 18+      | https://nodejs.org/                            |
| JDK      | 17+      | https://adoptium.net/                          |
| Maven    | 3.9+     | https://maven.apache.org/                      |
| MySQL    | 8.0+     | https://dev.mysql.com/downloads/               |
| Git      | 2.x      | https://git-scm.com/                           |
| Docker   | 24+      | https://www.docker.com/ （可选，用于容器化部署）|

### 4.2 数据库初始化

```bash
# 1. 登录 MySQL
mysql -u root -p

# 2. 创建数据库
CREATE DATABASE ai_interview DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 3. 创建专用用户（可选，生产环境推荐）
CREATE USER 'aiinterview'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON ai_interview.* TO 'aiinterview'@'localhost';
FLUSH PRIVILEGES;
```

### 4.3 前端环境配置

```bash
# 1. 进入前端目录
cd frontend

# 2. 安装依赖
npm install

# 3. 创建环境变量文件
# .env 文件内容
```

**.env（开发环境）**

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_APP_NAME=AI面试助手
VITE_APP_VERSION=1.0.0
```

**.env.production（生产环境）**

```env
VITE_API_BASE_URL=/api/v1
VITE_APP_NAME=AI面试助手
VITE_APP_VERSION=1.0.0
```

```bash
# 4. 启动开发服务器
npm run dev
# 访问 http://localhost:5173
```

### 4.4 后端环境配置

**application.yml 核心配置**

```yaml
server:
  port: 8080

spring:
  profiles:
    active: dev
  datasource:
    url: jdbc:mysql://localhost:3306/ai_interview?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8mb4
    username: root
    password: ${MYSQL_PASSWORD:password}
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
  jpa:
    hibernate:
      ddl-auto: validate  # 使用 Flyway 管理表结构，这里设为 validate
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQLDialect
        format_sql: true
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true

# JWT 配置
jwt:
  secret: ${JWT_SECRET:your-256-bit-secret-key-change-in-production-environment}
  expiration: 86400000  # 24小时（毫秒）

# AI 服务配置
ai:
  openai:
    api-key: ${OPENAI_API_KEY:}
    base-url: https://api.openai.com/v1
    model: gpt-4o-mini
    max-tokens: 2048
    temperature: 0.7
  deepseek:
    api-key: ${DEEPSEEK_API_KEY:}
    base-url: https://api.deepseek.com/v1
    model: deepseek-chat
  groq:
    api-key: ${GROQ_API_KEY:}
    base-url: https://api.groq.com/openai/v1
    model: llama-3.3-70b-versatile

# 语音识别配置
asr:
  openai:
    api-key: ${OPENAI_API_KEY:}
    base-url: https://api.openai.com/v1
    model: whisper-1
  groq:
    api-key: ${GROQ_API_KEY:}
    base-url: https://api.groq.com/openai/v1
    model: whisper-large-v3

# 文件上传配置
file:
  upload-dir: ${FILE_UPLOAD_DIR:./uploads}
  allowed-types: application/pdf
  max-size: 10485760  # 10MB

# 日志配置
logging:
  level:
    com.aiinterview: DEBUG
    org.springframework.security: INFO
  file:
    name: logs/app.log
```

```bash
# 启动后端
cd backend
mvn spring-boot:run
# 服务运行在 http://localhost:8080
```

### 4.5 Docker 快速启动（可选）

**docker-compose.yml**

```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: ai-interview-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: ai_interview
      MYSQL_CHARACTER_SET_SERVER: utf8mb4
      MYSQL_COLLATION_SERVER: utf8mb4_unicode_ci
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

volumes:
  mysql_data:
```

```bash
# 启动 MySQL 容器
docker-compose up -d mysql

# 查看状态
docker-compose ps
```

---

## 5. 数据库设计

### 5.1 ER 关系图

```
┌──────────┐     1:N     ┌──────────┐
│  users   │────────────→│ resumes  │
│          │             └──────────┘
│          │     1:N     ┌───────────┐
│          │────────────→│ companies │
│          │             └───────────┘
│          │     1:N     ┌────────────────────┐     1:N     ┌──────────────────────┐
│          │────────────→│ interview_sessions │────────────→│ interview_questions  │
└──────────┘             └────────────────────┘             └──────────────────────┘
                               │ N:1        │ N:1
                               ▼            ▼
                         ┌──────────┐ ┌───────────┐
                         │ resumes  │ │ companies │
                         └──────────┘ └───────────┘
```

### 5.2 表结构定义

#### users（用户表）

```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(100) UNIQUE NOT NULL COMMENT '用户名',
    email VARCHAR(100) UNIQUE NOT NULL COMMENT '邮箱',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    full_name VARCHAR(100) COMMENT '真实姓名',
    avatar_url VARCHAR(255) COMMENT '头像 URL',
    preferred_ai_model VARCHAR(50) DEFAULT 'gpt-4o-mini' COMMENT '偏好AI模型',
    preferred_asr_provider VARCHAR(50) DEFAULT 'openai' COMMENT '偏好语音识别',
    is_active BOOLEAN DEFAULT TRUE COMMENT '是否激活',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
```

#### resumes（简历表）

```sql
CREATE TABLE resumes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '所属用户',
    file_name VARCHAR(255) NOT NULL COMMENT '文件名',
    file_path VARCHAR(500) NOT NULL COMMENT '文件存储路径',
    file_size BIGINT COMMENT '文件大小（字节）',
    parsed_content LONGTEXT COMMENT '解析后的纯文本内容',
    is_default BOOLEAN DEFAULT FALSE COMMENT '是否为默认简历',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_is_default (is_default)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简历表';
```

#### companies（公司表）

```sql
CREATE TABLE companies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '所属用户',
    company_name VARCHAR(255) NOT NULL COMMENT '公司名称',
    company_info LONGTEXT COMMENT '公司简介',
    industry VARCHAR(100) COMMENT '所属行业',
    website VARCHAR(255) COMMENT '公司官网',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_company_name (company_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公司表';
```

#### interview_sessions（面试会话表）

```sql
CREATE TABLE interview_sessions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '所属用户',
    resume_id BIGINT COMMENT '使用的简历',
    company_id BIGINT COMMENT '面试公司',
    job_title VARCHAR(255) COMMENT '面试岗位名称',
    job_description TEXT COMMENT '岗位描述 / JD',
    ai_model VARCHAR(50) DEFAULT 'gpt-4o-mini' COMMENT '使用的AI模型',
    asr_provider VARCHAR(50) DEFAULT 'openai' COMMENT '使用的语音识别',
    session_status ENUM('ongoing', 'completed', 'paused') DEFAULT 'ongoing' COMMENT '会话状态',
    duration_seconds INT DEFAULT 0 COMMENT '面试时长（秒）',
    notes TEXT COMMENT '备注',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (resume_id) REFERENCES resumes(id) ON DELETE SET NULL,
    FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE SET NULL,
    INDEX idx_user_id (user_id),
    INDEX idx_session_status (session_status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试会话表';
```

#### interview_questions（问答记录表）

```sql
CREATE TABLE interview_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id BIGINT NOT NULL COMMENT '所属会话',
    question_text TEXT NOT NULL COMMENT '面试官问题',
    question_source ENUM('recognized', 'manual') DEFAULT 'recognized' COMMENT '问题来源',
    ai_answer_text LONGTEXT COMMENT 'AI生成的回答',
    ai_model_used VARCHAR(100) COMMENT '使用的AI模型',
    response_time_ms INT COMMENT 'AI响应耗时（毫秒）',
    user_feedback TINYINT COMMENT '用户反馈：1=有用，0=无用',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (session_id) REFERENCES interview_sessions(id) ON DELETE CASCADE,
    INDEX idx_session_id (session_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问答记录表';
```

### 5.3 关键设计说明

| 设计决策                     | 原因                                                     |
| ---------------------------- | -------------------------------------------------------- |
| `parsed_content` 存数据库    | 避免每次 AI 调用时重新解析 PDF，提高响应速度             |
| `job_title` / `job_description` | 让 AI 回答更有针对性，可根据岗位 JD 生成定制化回答       |
| `response_time_ms` 字段      | 方便监控 AI 服务性能，优化模型选择                       |
| `user_feedback` 字段         | 收集用户反馈，后续可用于优化 Prompt                      |
| 外键 ON DELETE SET NULL      | 删除简历/公司后，面试记录不丢失，只是关联字段置空        |
| `session_status` 用 ENUM     | 状态有限且固定，ENUM 比 VARCHAR 更节省空间               |

---

## 6. API 接口规范

### 6.1 通用规范

#### 基础 URL

```
开发环境: http://localhost:8080/api/v1
生产环境: https://your-domain.com/api/v1
```

#### 统一响应格式

```json
{
  "code": 0,
  "message": "success",
  "data": { },
  "timestamp": 1707206400000
}
```

#### 错误码定义

| 错误码 | 含义               | HTTP 状态码 |
| ------ | ------------------ | ----------- |
| 0      | 成功               | 200         |
| 1001   | 参数校验失败       | 400         |
| 1002   | 未授权/Token 无效  | 401         |
| 1003   | 权限不足           | 403         |
| 1004   | 资源不存在         | 404         |
| 2001   | 用户名已存在       | 409         |
| 2002   | 邮箱已注册         | 409         |
| 2003   | 密码不正确         | 401         |
| 3001   | 文件类型不支持     | 400         |
| 3002   | 文件大小超限       | 400         |
| 3003   | PDF 解析失败       | 500         |
| 4001   | AI 服务调用失败    | 502         |
| 4002   | AI 服务超时        | 504         |
| 4003   | 语音识别失败       | 502         |
| 5001   | 服务器内部错误     | 500         |

#### 认证方式

所有需要认证的接口在请求头中携带 JWT：

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

#### 分页参数

```
GET /api/v1/xxx?page=1&pageSize=10&sortBy=createdAt&sortOrder=desc
```

### 6.2 认证模块

#### POST /api/v1/auth/register — 用户注册

**请求**

```json
{
  "username": "zhangsan",
  "email": "zhangsan@example.com",
  "password": "Password123!"
}
```

**校验规则**

| 字段     | 规则                                         |
| -------- | -------------------------------------------- |
| username | 3-50 字符，字母数字下划线                    |
| email    | 合法邮箱格式                                 |
| password | 8-64 字符，至少包含大写、小写、数字各一个    |

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "注册成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "createdAt": "2026-02-06T10:00:00"
  },
  "timestamp": 1707206400000
}
```

**失败响应 (409)**

```json
{
  "code": 2001,
  "message": "用户名已存在",
  "data": null,
  "timestamp": 1707206400000
}
```

---

#### POST /api/v1/auth/login — 用户登录

**请求**

```json
{
  "username": "zhangsan",
  "password": "Password123!"
}
```

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": {
      "id": 1,
      "username": "zhangsan",
      "email": "zhangsan@example.com",
      "fullName": null,
      "avatarUrl": null
    }
  },
  "timestamp": 1707206400000
}
```

---

#### GET /api/v1/auth/me — 获取当前用户信息

**请求头**: `Authorization: Bearer {token}`

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "fullName": "张三",
    "avatarUrl": null,
    "preferredAiModel": "gpt-4o-mini",
    "preferredAsrProvider": "openai",
    "createdAt": "2026-02-06T10:00:00"
  },
  "timestamp": 1707206400000
}
```

---

### 6.3 简历模块

#### POST /api/v1/resumes/upload — 上传简历

**请求**: `Content-Type: multipart/form-data`

| 参数      | 类型    | 必填 | 说明             |
| --------- | ------- | ---- | ---------------- |
| file      | File    | 是   | PDF 文件         |
| isDefault | Boolean | 否   | 是否设为默认简历 |

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "上传成功",
  "data": {
    "id": 1,
    "fileName": "zhangsan_resume.pdf",
    "fileSize": 102400,
    "parsedContent": "张三\n高级Java开发工程师\n...",
    "isDefault": true,
    "createdAt": "2026-02-06T10:00:00"
  }
}
```

---

#### GET /api/v1/resumes — 获取简历列表

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "id": 1,
      "fileName": "zhangsan_resume.pdf",
      "fileSize": 102400,
      "isDefault": true,
      "createdAt": "2026-02-06T10:00:00"
    }
  ]
}
```

---

#### GET /api/v1/resumes/{id} — 获取简历详情

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 1,
    "fileName": "zhangsan_resume.pdf",
    "fileSize": 102400,
    "parsedContent": "张三\n高级Java开发工程师\n...",
    "isDefault": true,
    "createdAt": "2026-02-06T10:00:00"
  }
}
```

---

#### PUT /api/v1/resumes/{id}/default — 设为默认简历

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "已设为默认简历",
  "data": null
}
```

---

#### DELETE /api/v1/resumes/{id} — 删除简历

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "删除成功",
  "data": null
}
```

---

### 6.4 公司模块

#### POST /api/v1/companies — 创建公司信息

**请求**

```json
{
  "companyName": "字节跳动",
  "companyInfo": "字节跳动是一家全球化的互联网科技公司，旗下产品包括抖音、TikTok...",
  "industry": "互联网",
  "website": "https://www.bytedance.com"
}
```

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "创建成功",
  "data": {
    "id": 1,
    "companyName": "字节跳动",
    "companyInfo": "...",
    "industry": "互联网",
    "website": "https://www.bytedance.com",
    "createdAt": "2026-02-06T10:00:00"
  }
}
```

---

#### GET /api/v1/companies — 获取公司列表

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "id": 1,
      "companyName": "字节跳动",
      "industry": "互联网",
      "createdAt": "2026-02-06T10:00:00"
    }
  ]
}
```

---

#### GET /api/v1/companies/{id} — 获取公司详情

---

#### PUT /api/v1/companies/{id} — 更新公司信息

**请求**

```json
{
  "companyName": "字节跳动",
  "companyInfo": "更新后的公司简介...",
  "industry": "互联网",
  "website": "https://www.bytedance.com"
}
```

---

#### DELETE /api/v1/companies/{id} — 删除公司

---

### 6.5 面试模块

#### POST /api/v1/interviews/sessions — 创建面试会话

**请求**

```json
{
  "resumeId": 1,
  "companyId": 1,
  "jobTitle": "高级Java工程师",
  "jobDescription": "负责后端系统架构设计...",
  "aiModel": "gpt-4o-mini",
  "asrProvider": "openai"
}
```

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "面试会话已创建",
  "data": {
    "id": 1,
    "userId": 1,
    "resumeId": 1,
    "companyId": 1,
    "jobTitle": "高级Java工程师",
    "sessionStatus": "ongoing",
    "aiModel": "gpt-4o-mini",
    "asrProvider": "openai",
    "createdAt": "2026-02-06T10:00:00"
  }
}
```

---

#### POST /api/v1/interviews/transcribe — 语音转文字

**请求**: `Content-Type: multipart/form-data`

| 参数     | 类型   | 必填 | 说明                    |
| -------- | ------ | ---- | ----------------------- |
| audio    | File   | 是   | 音频文件（WAV/WebM/MP3）|
| language | String | 否   | 语言代码（默认 zh）     |
| provider | String | 否   | openai / groq           |

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "识别成功",
  "data": {
    "text": "请介绍一下你自己",
    "language": "zh",
    "duration": 5.2
  }
}
```

---

#### POST /api/v1/interviews/ask — 获取 AI 回答（普通模式）

**请求**

```json
{
  "sessionId": 1,
  "question": "请介绍一下你自己",
  "resumeId": 1,
  "companyId": 1,
  "jobTitle": "高级Java工程师",
  "aiModel": "gpt-4o-mini"
}
```

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "answer": "面试官您好，我叫张三，是一名拥有5年经验的Java开发工程师...",
    "aiModel": "gpt-4o-mini",
    "responseTimeMs": 450,
    "questionId": 1
  }
}
```

---

#### POST /api/v1/interviews/ask/stream — 获取 AI 回答（SSE 流式模式）

> **推荐使用此接口**，用户体验更好

**请求**（同普通模式）

**响应**: `Content-Type: text/event-stream`

```
data: {"type":"start","questionId":1}

data: {"type":"content","text":"面试官"}

data: {"type":"content","text":"您好，"}

data: {"type":"content","text":"我叫张三"}

...

data: {"type":"done","responseTimeMs":1200}
```

---

#### PUT /api/v1/interviews/sessions/{id}/complete — 结束面试会话

**请求**

```json
{
  "durationSeconds": 1800,
  "notes": "面试进行顺利，主要考察了项目经验和系统设计"
}
```

---

#### GET /api/v1/interviews/sessions — 获取面试历史列表

**请求参数**: `?page=1&pageSize=10`

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "total": 15,
    "page": 1,
    "pageSize": 10,
    "records": [
      {
        "id": 1,
        "companyName": "字节跳动",
        "jobTitle": "高级Java工程师",
        "questionCount": 12,
        "durationSeconds": 1800,
        "sessionStatus": "completed",
        "createdAt": "2026-02-05T14:30:00"
      }
    ]
  }
}
```

---

#### GET /api/v1/interviews/sessions/{id} — 获取面试详情（含问答记录）

**成功响应 (200)**

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 1,
    "companyName": "字节跳动",
    "jobTitle": "高级Java工程师",
    "durationSeconds": 1800,
    "sessionStatus": "completed",
    "createdAt": "2026-02-05T14:30:00",
    "questions": [
      {
        "id": 1,
        "questionText": "请介绍一下你自己",
        "aiAnswerText": "面试官您好...",
        "aiModelUsed": "gpt-4o-mini",
        "responseTimeMs": 450,
        "userFeedback": 1,
        "createdAt": "2026-02-05T14:31:00"
      }
    ]
  }
}
```

---

#### POST /api/v1/interviews/questions/{id}/feedback — 问答反馈

**请求**

```json
{
  "feedback": 1
}
```

> `1` = 有用，`0` = 无用

---

### 6.6 用户设置模块

#### PUT /api/v1/users/profile — 更新个人信息

**请求**

```json
{
  "fullName": "张三",
  "email": "newemail@example.com",
  "preferredAiModel": "deepseek-chat",
  "preferredAsrProvider": "groq"
}
```

---

#### PUT /api/v1/users/password — 修改密码

**请求**

```json
{
  "oldPassword": "OldPassword123!",
  "newPassword": "NewPassword456!"
}
```

---

## 7. 核心功能设计

### 7.1 AI 回答生成 — Prompt 工程

#### System Prompt 模板

```
你是一位专业的面试辅助助手。你的任务是根据候选人的简历和目标公司信息，为面试问题生成专业、自然、有说服力的回答建议。

要求：
1. 回答要自然流畅，像真人在面试中的回答，不要有AI痕迹
2. 紧密结合候选人的实际经历和技能
3. 针对目标公司和岗位特点，突出相关优势
4. 使用 STAR 法则组织行为面试类回答
5. 技术问题要专业准确，适当展示深度
6. 回答长度适中，核心内容控制在 200-500 字
7. 使用第一人称回答
```

#### User Prompt 模板

```
## 候选人简历
{resumeContent}

## 目标公司
- 公司：{companyName}
- 行业：{industry}
- 岗位：{jobTitle}
- 岗位描述：{jobDescription}

## 公司背景信息
{companyInfo}

## 面试官的问题
{question}

请生成一个专业、自然的面试回答建议：
```

### 7.2 语音录制 — 前端实现方案

```typescript
// composables/useAudioRecorder.ts 设计方案

interface UseAudioRecorderReturn {
  isRecording: Ref<boolean>
  audioBlob: Ref<Blob | null>
  duration: Ref<number>
  error: Ref<string | null>
  startRecording: () => Promise<void>
  stopRecording: () => Promise<Blob>
}

// 核心逻辑：
// 1. 使用 navigator.mediaDevices.getUserMedia() 获取麦克风权限
// 2. 使用 MediaRecorder API 录制音频
// 3. 输出格式：WebM (Chrome) 或 WAV
// 4. 录制时显示波形动画（可选）
```

**录音流程**

```
用户点击"开始录音"
  → 检查麦克风权限（首次会弹窗请求）
  → 创建 MediaRecorder 实例
  → 开始录制，显示录制状态和计时器
  → 收集音频数据块（ondataavailable）

用户点击"停止录音"
  → 停止 MediaRecorder
  → 合并音频数据块为 Blob
  → 自动上传到 /api/v1/interviews/transcribe
  → 显示识别结果
```

### 7.3 SSE 流式响应 — 前端实现方案

```typescript
// composables/useSSE.ts 设计方案

interface UseSSEReturn {
  content: Ref<string>          // 累积的回答文本
  isStreaming: Ref<boolean>     // 是否正在接收
  error: Ref<string | null>
  startStream: (url: string, body: object) => void
  stopStream: () => void
}

// 核心逻辑：
// 1. 使用 fetch() + ReadableStream 读取 SSE
// 2. 逐步解析 data: 事件
// 3. 实时更新 content ref，触发 UI 打字机效果
// 4. 处理 type: "done" 事件，结束流式接收
```

### 7.4 面试模式 — 完整工作流

```
┌─────────────────────────────────────────────────────┐
│                   面试模式界面                        │
│                                                      │
│  ┌──────────────────┐  ┌─────────────────────────┐  │
│  │ 左侧：面试控制    │  │ 右侧：AI 回答展示       │  │
│  │                   │  │                          │  │
│  │ [选择简历 ▼]     │  │  Q: 请介绍一下你自己     │  │
│  │ [选择公司 ▼]     │  │  A: 面试官您好，我叫张三 │  │
│  │ [岗位名称___]    │  │     是一名拥有5年...      │  │
│  │ [AI模型  ▼]      │  │                          │  │
│  │ [ASR     ▼]      │  │  Q: 你最大的优势是什么？ │  │
│  │                   │  │  A: 我认为我最大的优势   │  │
│  │ 🎙️ [开始录音]    │  │     是...▮(流式输出中)   │  │
│  │                   │  │                          │  │
│  │ 识别结果：        │  │                          │  │
│  │ "你最大的优势是"  │  │                          │  │
│  │                   │  │  [👍] [👎] 反馈按钮      │  │
│  │ [手动输入问题]    │  │                          │  │
│  │ [结束面试]        │  │  面试时长: 05:23         │  │
│  └──────────────────┘  └─────────────────────────┘  │
└─────────────────────────────────────────────────────┘
```

---

## 8. 前端开发规范

### 8.1 目录约定

| 目录         | 职责                   | 示例                        |
| ------------ | ---------------------- | --------------------------- |
| pages/       | 页面级组件（路由对应） | InterviewMode.vue           |
| components/  | 可复用 UI 组件         | AudioRecorder.vue           |
| composables/ | 组合式函数（Hook）     | useAudioRecorder.ts         |
| services/    | API 调用封装           | interviewService.ts         |
| stores/      | Pinia 状态管理         | interviewStore.ts           |
| types/       | TypeScript 类型定义    | index.ts                    |
| utils/       | 工具函数               | http.ts                     |

### 8.2 Vue 组件结构

```vue
<template>
  <!-- 模板代码，保持简洁 -->
</template>

<script setup lang="ts">
/**
 * 组件说明
 * @description 简要描述组件功能
 */

// ==================== 1. 导入 ====================
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

// ==================== 2. 类型定义 ====================
interface Props {
  title: string
  modelValue?: boolean
}

// ==================== 3. Props / Emits ====================
const props = withDefaults(defineProps<Props>(), {
  modelValue: false,
})
const emit = defineEmits<{
  'update:modelValue': [value: boolean]
}>()

// ==================== 4. 响应式变量 ====================
const loading = ref(false)
const dataList = ref<Item[]>([])

// ==================== 5. 计算属性 ====================
const isEmpty = computed(() => dataList.value.length === 0)

// ==================== 6. 方法 ====================
async function fetchData() {
  loading.value = true
  try {
    // ...
  } catch (error) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// ==================== 7. 生命周期 ====================
onMounted(() => {
  fetchData()
})
</script>

<style scoped>
/* 组件样式 */
</style>
```

### 8.3 命名规范

| 类型         | 风格           | 示例                       |
| ------------ | -------------- | -------------------------- |
| 文件名       | PascalCase     | `ResumeManagement.vue`     |
| 组件名       | PascalCase     | `AudioRecorder`            |
| 变量/函数    | camelCase      | `handleSubmit`, `isLoading`|
| 常量         | UPPER_SNAKE    | `API_BASE_URL`             |
| TypeScript 接口 | PascalCase + I前缀（可选）| `User`, `ApiResponse` |
| 组合式函数   | use 前缀       | `useAudioRecorder`         |
| 事件名       | camelCase      | `@update:modelValue`       |

### 8.4 TypeScript 类型定义

```typescript
// types/index.ts

/** 通用 API 响应 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  timestamp: number
}

/** 分页响应 */
export interface PageResponse<T> {
  total: number
  page: number
  pageSize: number
  records: T[]
}

/** 用户信息 */
export interface User {
  id: number
  username: string
  email: string
  fullName: string | null
  avatarUrl: string | null
  preferredAiModel: string
  preferredAsrProvider: string
  createdAt: string
}

/** 登录响应 */
export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  user: User
}

/** 简历信息 */
export interface Resume {
  id: number
  fileName: string
  fileSize: number
  parsedContent?: string
  isDefault: boolean
  createdAt: string
}

/** 公司信息 */
export interface Company {
  id: number
  companyName: string
  companyInfo?: string
  industry: string
  website?: string
  createdAt: string
}

/** 面试会话 */
export interface InterviewSession {
  id: number
  resumeId: number | null
  companyId: number | null
  companyName?: string
  jobTitle?: string
  jobDescription?: string
  aiModel: string
  asrProvider: string
  sessionStatus: 'ongoing' | 'completed' | 'paused'
  durationSeconds: number
  questionCount?: number
  createdAt: string
}

/** 问答记录 */
export interface InterviewQuestion {
  id: number
  sessionId: number
  questionText: string
  questionSource: 'recognized' | 'manual'
  aiAnswerText: string
  aiModelUsed: string
  responseTimeMs: number
  userFeedback: number | null
  createdAt: string
}

/** 语音识别结果 */
export interface TranscribeResult {
  text: string
  language: string
  duration: number
}

/** AI 回答结果 */
export interface AIAnswerResult {
  answer: string
  aiModel: string
  responseTimeMs: number
  questionId: number
}

/** SSE 事件类型 */
export type SSEEventType = 'start' | 'content' | 'done' | 'error'

export interface SSEEvent {
  type: SSEEventType
  text?: string
  questionId?: number
  responseTimeMs?: number
  error?: string
}

/** AI 模型选项 */
export type AIModel = 'gpt-4o-mini' | 'deepseek-chat' | 'llama-3.3-70b-versatile'

/** ASR 提供商 */
export type ASRProvider = 'openai' | 'groq'
```

### 8.5 API 服务层模板

```typescript
// services/resumeService.ts

import http from '@/utils/http'
import type { ApiResponse, Resume } from '@/types'

export const resumeService = {
  /** 上传简历 */
  upload(file: File, isDefault = false): Promise<ApiResponse<Resume>> {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('isDefault', String(isDefault))
    return http.post('/resumes/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  /** 获取简历列表 */
  getList(): Promise<ApiResponse<Resume[]>> {
    return http.get('/resumes')
  },

  /** 获取简历详情 */
  getDetail(id: number): Promise<ApiResponse<Resume>> {
    return http.get(`/resumes/${id}`)
  },

  /** 设为默认简历 */
  setDefault(id: number): Promise<ApiResponse<void>> {
    return http.put(`/resumes/${id}/default`)
  },

  /** 删除简历 */
  delete(id: number): Promise<ApiResponse<void>> {
    return http.delete(`/resumes/${id}`)
  },
}
```

---

## 9. 后端开发规范

### 9.1 分层架构

```
Controller → Service → Repository → Database
    ↕            ↕
   DTO        Entity
```

| 层       | 职责                                     |
| -------- | ---------------------------------------- |
| Controller | 接收请求、参数校验、调用 Service、返回响应 |
| Service  | 业务逻辑、事务管理、调用多个 Repository   |
| Repository | 数据访问、SQL 查询                       |
| Entity   | 数据库表映射                              |
| DTO      | 请求/响应数据传输对象                     |

### 9.2 Controller 模板

```java
@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
@Slf4j
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/upload")
    public ApiResponse<ResumeDTO> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "isDefault", defaultValue = "false") Boolean isDefault,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        log.info("用户 {} 上传简历: {}", userDetails.getUsername(), file.getOriginalFilename());
        ResumeDTO result = resumeService.uploadResume(file, isDefault, userDetails.getUsername());
        return ApiResponse.success("上传成功", result);
    }

    @GetMapping
    public ApiResponse<List<ResumeDTO>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        List<ResumeDTO> list = resumeService.getUserResumes(userDetails.getUsername());
        return ApiResponse.success(list);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        resumeService.deleteResume(id, userDetails.getUsername());
        return ApiResponse.success("删除成功", null);
    }
}
```

### 9.3 Service 模板

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final PDFParserService pdfParserService;
    
    @Value("${file.upload-dir}")
    private String uploadDir;

    @Transactional
    public ResumeDTO uploadResume(MultipartFile file, Boolean isDefault, String username) {
        // 1. 校验文件
        validateFile(file);
        
        // 2. 查找用户
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(1004, "用户不存在"));
        
        // 3. 保存文件到磁盘
        String filePath = saveFile(file, user.getId());
        
        // 4. 解析 PDF 内容
        String parsedContent = pdfParserService.parse(filePath);
        
        // 5. 如果设为默认，取消其他默认简历
        if (Boolean.TRUE.equals(isDefault)) {
            resumeRepository.clearDefaultByUserId(user.getId());
        }
        
        // 6. 保存到数据库
        Resume resume = new Resume();
        resume.setUser(user);
        resume.setFileName(file.getOriginalFilename());
        resume.setFilePath(filePath);
        resume.setFileSize(file.getSize());
        resume.setParsedContent(parsedContent);
        resume.setIsDefault(isDefault);
        
        resume = resumeRepository.save(resume);
        log.info("简历上传成功: id={}, userId={}", resume.getId(), user.getId());
        
        return toDTO(resume);
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(1001, "文件不能为空");
        }
        if (!"application/pdf".equals(file.getContentType())) {
            throw new BusinessException(3001, "仅支持 PDF 格式");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new BusinessException(3002, "文件大小不能超过 10MB");
        }
    }
}
```

### 9.4 Entity 模板

```java
@Entity
@Table(name = "resumes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Resume {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "parsed_content", columnDefinition = "LONGTEXT")
    private String parsedContent;

    @Column(name = "is_default")
    private Boolean isDefault = false;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
```

### 9.5 Repository 模板

```java
public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("UPDATE Resume r SET r.isDefault = false WHERE r.user.id = :userId")
    void clearDefaultByUserId(@Param("userId") Long userId);

    long countByUserId(Long userId);
}
```

### 9.6 异常处理

```java
// BusinessException.java
@Getter
public class BusinessException extends RuntimeException {
    private final int code;
    
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}

// GlobalExceptionHandler.java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
        log.warn("业务异常: code={}, msg={}", e.getCode(), e.getMessage());
        return ResponseEntity.ok(ApiResponse.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(ApiResponse.error(1001, msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception e) {
        log.error("未知异常", e);
        return ResponseEntity.status(500)
                .body(ApiResponse.error(5001, "服务器内部错误"));
    }
}
```

### 9.7 AI 服务调用模板

```java
@Service
@Slf4j
public class AIService {

    @Value("${ai.openai.api-key}")
    private String openaiApiKey;

    @Value("${ai.openai.base-url}")
    private String openaiBaseUrl;

    private final OkHttpClient httpClient;

    /**
     * 调用 AI 模型生成回答（非流式）
     */
    public String generateAnswer(String systemPrompt, String userPrompt, String model) {
        String url = openaiBaseUrl + "/chat/completions";
        
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", model);
        requestBody.put("max_tokens", 2048);
        requestBody.put("temperature", 0.7);
        requestBody.put("messages", new JSONArray()
            .put(new JSONObject().put("role", "system").put("content", systemPrompt))
            .put(new JSONObject().put("role", "user").put("content", userPrompt))
        );

        Request request = new Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer " + openaiApiKey)
            .addHeader("Content-Type", "application/json")
            .post(RequestBody.create(requestBody.toString(), MediaType.parse("application/json")))
            .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new BusinessException(4001, "AI 服务调用失败: " + response.code());
            }
            JSONObject json = new JSONObject(response.body().string());
            return json.getJSONArray("choices")
                       .getJSONObject(0)
                       .getJSONObject("message")
                       .getString("content");
        } catch (IOException e) {
            throw new BusinessException(4002, "AI 服务请求超时");
        }
    }

    /**
     * 调用 AI 模型生成回答（SSE 流式）
     * 使用 Spring 的 SseEmitter 实现
     */
    public void generateAnswerStream(String systemPrompt, String userPrompt, 
                                      String model, SseEmitter emitter) {
        // 设置 stream: true
        // 逐行读取 SSE 响应
        // 通过 emitter.send() 推送到前端
        // 详细实现见开发任务 4
    }
}
```

---

## 10. 安全设计

### 10.1 认证流程

```
1. 用户登录 → 后端验证用户名/密码 → 生成 JWT Token → 返回给前端
2. 前端保存 Token 到 localStorage
3. 后续请求在 Header 中携带 Token
4. 后端 Security Filter 拦截请求 → 验证 Token → 提取用户信息 → 放行
```

### 10.2 Security 配置要点

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // 公开路径（无需认证）
    private static final String[] PUBLIC_PATHS = {
        "/api/v1/auth/login",
        "/api/v1/auth/register",
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())          // 前后端分离，禁用 CSRF
            .cors(cors -> cors.configurationSource(corsConfig()))  // 配置 CORS
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))  // 无状态
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_PATHS).permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
}
```

### 10.3 安全清单

| 安全措施              | 实现方式                                 | 状态 |
| --------------------- | ---------------------------------------- | ---- |
| 密码加密存储          | BCrypt 哈希                              | ✅   |
| JWT Token 认证        | JJWT 库，HS256 签名                     | ✅   |
| CORS 跨域配置         | Spring Security CorsConfiguration        | 📋   |
| 文件上传类型校验      | 校验 Content-Type 和文件扩展名           | 📋   |
| 文件大小限制          | Spring multipart 配置 + 业务层校验       | 📋   |
| SQL 注入防护          | JPA 参数化查询                           | ✅   |
| XSS 防护              | 前端使用 v-text / textContent            | 📋   |
| 敏感信息脱敏          | API Key 不写入代码，使用环境变量         | 📋   |
| 请求频率限制          | 可选：使用 Bucket4j 或自定义拦截器       | 📋   |
| Token 过期与刷新      | 24 小时过期，前端拦截 401 跳转登录       | 📋   |

---

## 11. 性能优化

### 11.1 前端优化

| 优化项                | 方案                                         | 优先级 |
| --------------------- | -------------------------------------------- | ------ |
| 首屏加载              | 路由懒加载 `() => import('...')`             | P0     |
| AI 回答延迟感知       | SSE 流式 + 打字机效果                        | P0     |
| 大列表渲染            | 虚拟滚动（面试记录多时）                     | P2     |
| 静态资源              | Vite 自动代码分割 + gzip                     | P1     |
| 状态缓存              | Pinia 持久化 + 合理的缓存失效策略            | P1     |

### 11.2 后端优化

| 优化项                | 方案                                         | 优先级 |
| --------------------- | -------------------------------------------- | ------ |
| AI 响应速度           | 流式响应（SSE），不等完整结果                | P0     |
| 数据库查询            | 合理索引 + 分页查询                          | P1     |
| 连接池                | HikariCP（Spring Boot 默认）                 | ✅     |
| PDF 解析结果缓存      | 解析结果存 DB，避免重复解析                  | ✅     |
| AI API 超时控制       | OkHttp 设置连接/读取超时                     | P0     |
| 异步处理              | `@Async` 处理日志、统计等非核心逻辑          | P2     |

### 11.3 AI 模型选择建议

| 场景         | 推荐模型                | 理由                         |
| ------------ | ----------------------- | ---------------------------- |
| 日常使用     | GPT-4o-mini             | 性价比高，响应快，质量好     |
| 中文面试     | DeepSeek-V3             | 中文理解和表达能力强         |
| 免费/极速    | Groq Llama 3.3 70B      | 免费，延迟极低（< 500ms）   |
| 技术深度     | GPT-4o / DeepSeek-R1    | 复杂技术问题质量更高         |

---

## 12. 开发任务清单

### Phase 1: 基础功能完善（第 1-2 周）

| #  | 任务                          | 前/后端 | 文件                                    | 状态 |
| -- | ----------------------------- | ------- | --------------------------------------- | ---- |
| 1  | 创建 Company 实体类           | 后端    | entity/Company.java                     | 📋   |
| 2  | 创建 InterviewQuestion 实体类 | 后端    | entity/InterviewQuestion.java           | 📋   |
| 3  | 创建所有 Repository 接口      | 后端    | repository/*.java                       | 📋   |
| 4  | 实现 ResumeService            | 后端    | service/ResumeService.java              | 📋   |
| 5  | 实现 CompanyService           | 后端    | service/CompanyService.java             | 📋   |
| 6  | 实现 InterviewService         | 后端    | service/InterviewService.java           | 📋   |
| 7  | 实现 ResumeController         | 后端    | controller/ResumeController.java        | 📋   |
| 8  | 实现 CompanyController        | 后端    | controller/CompanyController.java       | 📋   |
| 9  | 实现 InterviewController      | 后端    | controller/InterviewController.java     | 📋   |
| 10 | 创建 Flyway 迁移脚本          | 后端    | db/migration/V1-V5.sql                  | 📋   |
| 11 | 创建 DTO 类                   | 后端    | dto/*.java                              | 📋   |
| 12 | 创建 BusinessException        | 后端    | exception/BusinessException.java        | 📋   |

### Phase 2: 前端页面开发（第 2-3 周）

| #  | 任务                          | 前/后端 | 文件                                    | 状态 |
| -- | ----------------------------- | ------- | --------------------------------------- | ---- |
| 13 | TypeScript 类型定义           | 前端    | types/index.ts                          | 📋   |
| 14 | 简历 API 服务                 | 前端    | services/resumeService.ts               | 📋   |
| 15 | 公司 API 服务                 | 前端    | services/companyService.ts              | 📋   |
| 16 | 面试 API 服务                 | 前端    | services/interviewService.ts            | 📋   |
| 17 | 简历管理页面                  | 前端    | pages/ResumeManagement.vue              | 📋   |
| 18 | 公司管理页面                  | 前端    | pages/CompanyManagement.vue             | 📋   |
| 19 | 面试历史页面                  | 前端    | pages/InterviewHistory.vue              | 📋   |
| 20 | 个人设置页面                  | 前端    | pages/UserProfile.vue                   | 📋   |
| 21 | Pinia Store（简历/公司/面试） | 前端    | stores/*.ts                             | 📋   |

### Phase 3: 核心功能集成（第 3-4 周）

| #  | 任务                          | 前/后端 | 文件                                    | 状态 |
| -- | ----------------------------- | ------- | --------------------------------------- | ---- |
| 22 | 完善 AIService（API 调用）    | 后端    | service/AIService.java                  | 📋   |
| 23 | 实现 SSE 流式响应             | 后端    | controller/InterviewController.java     | 📋   |
| 24 | 完善 ASRService（API 调用）   | 后端    | service/ASRService.java                 | 📋   |
| 25 | 录音 Hook                     | 前端    | composables/useAudioRecorder.ts         | 📋   |
| 26 | SSE Hook                      | 前端    | composables/useSSE.ts                   | 📋   |
| 27 | 完善面试模式页面              | 前端    | pages/InterviewMode.vue                 | 📋   |

### Phase 4: 优化与完善（第 4-5 周）

| #  | 任务                          | 前/后端 | 说明                                    | 状态 |
| -- | ----------------------------- | ------- | --------------------------------------- | ---- |
| 28 | 用户反馈功能                  | 全栈    | 问答反馈（有用/无用）                   | 📋   |
| 29 | 面试记录导出                  | 全栈    | 导出为 Markdown / PDF                   | 📋   |
| 30 | UI 美化                       | 前端    | 响应式布局、动画效果                    | 📋   |
| 31 | 错误处理完善                  | 全栈    | 网络异常、超时处理                      | 📋   |
| 32 | Docker 部署                   | DevOps  | Dockerfile + docker-compose             | 📋   |

---

## 13. 测试策略

### 13.1 后端测试

| 测试层       | 工具              | 范围                              |
| ------------ | ----------------- | --------------------------------- |
| 单元测试     | JUnit 5 + Mockito | Service 层业务逻辑                |
| 集成测试     | Spring Boot Test  | Controller 层 API 端点            |
| 数据库测试   | H2 内存数据库     | Repository 层查询逻辑             |

```java
// Service 层单元测试示例
@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {
    
    @Mock
    private ResumeRepository resumeRepository;
    
    @InjectMocks
    private ResumeService resumeService;
    
    @Test
    void shouldUploadResumeSuccessfully() {
        // Given
        MockMultipartFile file = new MockMultipartFile(
            "file", "resume.pdf", "application/pdf", "content".getBytes());
        
        // When & Then
        // ...
    }
}
```

### 13.2 前端测试

| 测试类型     | 工具           | 范围                         |
| ------------ | -------------- | ---------------------------- |
| 组件测试     | Vitest + Vue Test Utils | 关键组件交互逻辑   |
| API Mock     | MSW (Mock Service Worker) | 模拟后端 API 响应  |

### 13.3 手动测试清单

- [ ] 注册 → 登录 → 查看仪表盘
- [ ] 上传 PDF 简历 → 查看解析内容
- [ ] 创建公司信息 → 编辑 → 删除
- [ ] 开始面试模式 → 录音 → 识别 → AI 回答
- [ ] 手动输入问题 → AI 回答
- [ ] 查看面试历史 → 查看详情
- [ ] Token 过期 → 自动跳转登录页

---

## 14. 部署方案

### 14.1 开发环境

```bash
# 终端 1：启动后端
cd backend && mvn spring-boot:run

# 终端 2：启动前端
cd frontend && npm run dev

# 终端 3：MySQL（如使用 Docker）
docker-compose up -d mysql
```

### 14.2 生产构建

```bash
# 前端构建
cd frontend
npm run build
# 产物在 dist/ 目录

# 后端构建
cd backend
mvn clean package -DskipTests
# 产物在 target/ai-interview-assistant-1.0.0.jar
```

### 14.3 生产部署（Nginx + Java）

**Nginx 配置**

```nginx
server {
    listen 80;
    server_name your-domain.com;

    # 前端静态文件
    location / {
        root /opt/ai-interview/frontend/dist;
        try_files $uri $uri/ /index.html;
    }

    # 后端 API 代理
    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        
        # SSE 流式响应配置
        proxy_buffering off;
        proxy_cache off;
        proxy_set_header Connection '';
        proxy_http_version 1.1;
        chunked_transfer_encoding off;
    }
}
```

### 14.4 部署检查清单

- [ ] 前端构建成功（`npm run build`）
- [ ] 后端构建成功（`mvn clean package`）
- [ ] 数据库已初始化（Flyway 自动执行）
- [ ] 环境变量已配置（JWT_SECRET, API Keys）
- [ ] CORS 配置正确
- [ ] Nginx 配置 SSE 代理（关闭 buffering）
- [ ] HTTPS 证书已配置
- [ ] 日志文件路径已创建
- [ ] 文件上传目录已创建且有写权限
- [ ] 防火墙放行 80/443 端口

---

## 15. 常见问题与调试

### 15.1 前端调试

**问题：API 请求 401**

```
原因：Token 过期或未携带
排查：
1. 打开浏览器 F12 → Network 标签
2. 检查请求头是否携带 Authorization
3. 检查 localStorage 中的 token 是否存在
4. 检查 token 是否过期（https://jwt.io 解码查看 exp）
```

**问题：录音无法启动**

```
原因：浏览器麦克风权限被拒绝
排查：
1. 检查浏览器地址栏是否有麦克风权限图标
2. 确认使用 HTTPS 或 localhost（HTTP 下无法使用 getUserMedia）
3. 查看控制台错误信息（NotAllowedError / NotFoundError）
```

**问题：SSE 流式响应中断**

```
原因：可能是代理服务器缓冲或超时
排查：
1. 开发环境直连后端是否正常
2. 检查 Nginx 是否配置了 proxy_buffering off
3. 检查后端 SseEmitter 超时设置
```

### 15.2 后端调试

**问题：PDF 解析乱码**

```
排查：
1. 确认 PDF 文件编码正确（非扫描件图片）
2. 检查 PDFBox 版本是否支持中文
3. 尝试使用 pdftotext 命令行工具验证
```

**问题：AI API 调用超时**

```
排查：
1. 检查网络是否能访问 API 地址（curl 测试）
2. 检查 API Key 是否有效
3. 检查 OkHttp 超时配置（建议 connectTimeout=10s, readTimeout=60s）
4. 如使用代理，检查代理配置
```

**常用调试命令**

```bash
# 测试登录接口
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"zhangsan","password":"Password123!"}'

# 测试需要认证的接口
curl http://localhost:8080/api/v1/resumes \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"

# 测试文件上传
curl -X POST http://localhost:8080/api/v1/resumes/upload \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -F "file=@./resume.pdf" \
  -F "isDefault=true"

# 查看后端日志
tail -f logs/app.log

# 查看 MySQL 连接数
mysql -u root -p -e "SHOW STATUS LIKE 'Threads_connected';"
```

---

## 16. 快速命令参考

### 前端命令

```bash
npm install              # 安装依赖
npm run dev              # 启动开发服务器（http://localhost:5173）
npm run build            # 构建生产版本
npm run preview          # 预览构建结果
npm run lint             # 代码检查
npm run type-check       # TypeScript 类型检查
```

### 后端命令

```bash
mvn clean install        # 构建项目
mvn spring-boot:run      # 启动应用（http://localhost:8080）
mvn test                 # 运行测试
mvn clean package -DskipTests  # 构建 JAR 包
java -jar target/ai-interview-assistant-1.0.0.jar  # 运行 JAR
```

### Docker 命令

```bash
docker-compose up -d mysql      # 启动 MySQL
docker-compose down             # 停止所有容器
docker-compose logs -f mysql    # 查看 MySQL 日志
```

### Git 工作流

```bash
git checkout -b feature/xxx     # 创建功能分支
git add . && git commit -m "feat: xxx"  # 提交
git push -u origin feature/xxx  # 推送
```

**Commit Message 规范**

| 前缀     | 用途             | 示例                                    |
| -------- | ---------------- | --------------------------------------- |
| feat     | 新功能           | feat: 添加简历上传功能                  |
| fix      | 修复 Bug         | fix: 修复 Token 过期未跳转问题          |
| refactor | 重构             | refactor: 优化 AI 服务调用逻辑          |
| docs     | 文档             | docs: 更新 API 文档                     |
| style    | 样式调整         | style: 调整面试模式页面布局             |
| chore    | 构建/依赖        | chore: 升级 Element Plus 版本           |

---

## 附录 A: 提问模板

当需要 AI 协助开发时，请使用以下模板：

```
## 任务描述
[简要说明要实现的功能]

## 相关文件
- 文件1: [路径]
- 文件2: [路径]

## 当前状态
[已完成的部分]

## 期望结果
[功能完成后的效果]

## 遇到的问题（如有）
[错误信息或异常行为]
```

**示例**:

```
## 任务描述
实现简历管理页面，支持上传、列表展示、删除功能

## 相关文件
- 前端页面: frontend/src/pages/ResumeManagement.vue
- API 服务: frontend/src/services/resumeService.ts
- 后端接口: backend/.../controller/ResumeController.java

## 当前状态
后端 API 已完成，前端页面还未创建

## 期望结果
- 显示当前用户的所有简历列表
- 支持拖拽或点击上传 PDF
- 支持设置默认简历
- 支持删除简历
- 上传后自动解析并显示内容预览
```

---

> **文档维护说明**: 本文档应随项目开发进度持续更新。完成一个任务后，请将对应状态从 📋 改为 ✅。
