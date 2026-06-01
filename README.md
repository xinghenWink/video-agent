# Video Agent

一个面向短剧创作的 AI Agent 平台。用户输入自然语言创作意图后，系统通过多 Agent 流程完成剧本生成、角色设计、分镜拆解，并为后续分镜图片生成、视频生成和最终合成提供工程基础。

## 项目简介

Video Agent 旨在把短剧生产流程拆解成可编排的智能体任务，让创作者可以从一句需求快速启动短剧内容生产。例如：

> 生成一个都市爱情短剧，节奏紧凑，有反转，适合 1 分钟短视频。

平台会围绕该意图创建项目，并进入自动化生产流程：

```text
用户意图 → 剧本生成 → 角色提取 → 分镜拆解 → 分镜图片 → 分镜视频 → 最终合成
```

当前仓库包含前端应用、后端服务、Agent 编排模块、Prompt 模板、项目管理 API、Pipeline 启动与状态查询接口，适合作为 AI 短剧生成平台的 MVP 基础工程。

## 核心能力

* **项目创建与管理**：创建短剧项目，查看项目列表、项目详情与生产状态。
* **AI 剧本生成**：根据用户输入的题材、风格和剧情方向生成短剧剧本。
* **角色提取与设定**：从剧本中提取核心角色，并生成角色基础信息。
* **分镜拆解**：将剧本文本拆解为可用于图片或视频生成的分镜结构。
* **Pipeline 编排**：通过后端 Pipeline 将剧本、角色、分镜等 Agent 串联执行。
* **前后端分离**：前端使用 Next.js，后端使用 Spring Boot，便于独立开发与部署。
* **大模型接入**：后端基于 Spring AI，可接入 OpenAI 兼容接口，目前配置示例包含 DeepSeek。
* **图片生成扩展**：配置中预留 Kling 图片生成相关参数，可继续扩展到分镜图和视频生成链路。

## 技术栈

### 前端

* Next.js 15
* React 19
* TypeScript
* Tailwind CSS
* Zustand

### 后端

* Java 17
* Spring Boot 3
* Spring AI
* Spring Web
* Spring WebSocket
* Spring Data JPA
* H2 Database
* Maven

### AI 与生成服务

* DeepSeek / OpenAI Compatible API
* Kling 图片生成接口配置
* Prompt 模板驱动的 Agent 工作流

## 项目结构

```text
video-agent/
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/videoagent/
│       │   ├── VideoAgentApplication.java
│       │   ├── agent/
│       │   │   ├── character/
│       │   │   ├── image/
│       │   │   ├── orchestrator/
│       │   │   ├── script/
│       │   │   └── storyboard/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── model/
│       │   ├── repository/
│       │   ├── service/
│       │   ├── util/
│       │   └── websocket/
│       └── resources/
│           ├── application.yml
│           └── prompts/
│               ├── script-generation.txt
│               ├── character-extraction.txt
│               └── storyboard-breakdown.txt
│
├── frontend/
│   ├── app/
│   │   ├── page.tsx
│   │   ├── layout.tsx
│   │   ├── globals.css
│   │   └── projects/
│   ├── components/
│   │   ├── CharacterCards.tsx
│   │   ├── PipelineProgress.tsx
│   │   ├── ScriptViewer.tsx
│   │   └── StoryboardList.tsx
│   ├── lib/
│   │   ├── api.ts
│   │   ├── store.ts
│   │   └── websocket.ts
│   ├── package.json
│   ├── next.config.js
│   ├── tailwind.config.js
│   └── tsconfig.json
│
├── PLAN.md
└── .gitignore
```

## 系统架构

系统采用前后端分离架构：

```text
┌─────────────────────┐
│      Frontend       │
│ Next.js + React     │
│ Project UI / Status │
└──────────┬──────────┘
           │ REST API / WebSocket
┌──────────▼──────────┐
│       Backend       │
│ Spring Boot         │
│ Project API         │
│ Pipeline Engine     │
└──────────┬──────────┘
           │
┌──────────▼──────────┐
│      AI Agents      │
│ Script Agent        │
│ Character Agent     │
│ Storyboard Agent    │
│ Image Agent         │
└──────────┬──────────┘
           │
┌──────────▼──────────┐
│ External AI Service │
│ LLM / Image API     │
└─────────────────────┘
```

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/xinghenWink/video-agent.git
cd video-agent
```

### 2. 启动后端

```bash
cd backend
```

配置大模型 API Key：

```bash
# macOS / Linux
export SPRING_AI_OPENAI_API_KEY=your_api_key

# Windows PowerShell
$env:SPRING_AI_OPENAI_API_KEY="your_api_key"
```

如需使用图片生成能力，还需要配置 Kling 相关环境变量：

```bash
export KLING_ACCESS_KEY=your_kling_access_key
export KLING_SECRET_KEY=your_kling_secret_key
```

启动后端：

```bash
mvn spring-boot:run
```

后端默认运行在：

```text
http://localhost:8080
```

H2 控制台默认地址：

```text
http://localhost:8080/h2-console
```

默认 JDBC URL：

```text
jdbc:h2:mem:videoagent
```

### 3. 启动前端

新开一个终端：

```bash
cd frontend
npm install
npm run dev
```

前端默认运行在：

```text
http://localhost:3000
```

前端已配置 `/api/:path*` 代理到后端 `http://localhost:8080/api/:path*`，本地开发时请确保后端服务已启动。

## API 接口

后端接口基础路径为：

```text
/api/projects
```

### 创建项目

```http
POST /api/projects
Content-Type: application/json
```

请求示例：

```json
{
  "title": "都市爱情短剧",
  "intent": "生成一个都市爱情短剧，节奏紧凑，有反转，适合1分钟短视频"
}
```

### 获取项目列表

```http
GET /api/projects
```

### 获取项目详情

```http
GET /api/projects/{id}
```

### 启动生成流程

```http
POST /api/projects/{id}/run
```

### 查询生成状态

```http
GET /api/projects/{id}/status
```

## cURL 示例

创建项目：

```bash
curl -X POST http://localhost:8080/api/projects \
  -H "Content-Type: application/json" \
  -d '{
    "title": "都市爱情短剧",
    "intent": "生成一个都市爱情短剧，节奏紧凑，有反转，适合1分钟短视频"
  }'
```

启动 Pipeline：

```bash
curl -X POST http://localhost:8080/api/projects/1/run
```

查询状态：

```bash
curl http://localhost:8080/api/projects/1/status
```

## Prompt 模板

后端 Prompt 模板位于：

```text
backend/src/main/resources/prompts/
```

当前包含：

* `script-generation.txt`：剧本生成 Prompt。
* `character-extraction.txt`：角色提取 Prompt。
* `storyboard-breakdown.txt`：分镜拆解 Prompt。

修改这些文件可以调整 AI 输出风格、剧情结构、角色字段和分镜颗粒度。

## 推荐后续迭代方向

* 完善图片生成 Agent 的前端展示与失败重试机制。
* 增加视频生成 Agent 和最终成片合成能力。
* 增加任务队列，避免长任务阻塞请求线程。
* 增加用户系统和项目权限控制。
* 将 H2 替换为 PostgreSQL，用于生产环境持久化。
* 增加 MinIO / S3，用于存储图片、视频和中间文件。
* 增加 Redis，用于缓存任务状态和 WebSocket 推送状态。
* 增加 Docker Compose，一键启动前端、后端、数据库和对象存储。
* 增加单元测试、集成测试和端到端测试。

## 常见问题

### 1. 前端请求接口失败怎么办？

请确认后端服务是否已启动，并检查后端是否运行在 `http://localhost:8080`。前端开发环境会将 `/api` 请求代理到后端。

### 2. Pipeline 运行失败怎么办？

请检查：

* 大模型 API Key 是否配置。
* `application.yml` 中模型名称和接口地址是否正确。
* 后端日志中是否有模型调用错误、网络错误或 JSON 解析错误。
* Prompt 输出格式是否和后端解析逻辑匹配。

### 3. H2 数据会持久保存吗？

当前默认使用内存模式 H2 数据库，服务重启后数据会丢失。如需长期保存，请切换到 PostgreSQL 或其他持久化数据库。

### 4. 可以接入其他大模型吗？

可以。后端基于 Spring AI 和 OpenAI Compatible 配置方式，只要目标模型服务兼容相应接口，就可以通过修改 `application.yml` 中的 base URL、API Key 和模型名称进行接入。

## 当前状态

该项目目前更适合作为 AI 短剧生成平台的 MVP / 原型工程。现有代码已经具备前后端基础结构、项目管理接口、Agent 模块划分、Prompt 模板和 Pipeline 编排基础。生产环境使用前，建议补充持久化存储、鉴权、任务队列、异常恢复、日志追踪、文件存储和部署配置。

## License

当前仓库暂未声明 License。正式开源或商用前，需要补充合适的开源协议或版权声明。
