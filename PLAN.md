# AI短剧Agent平台 — 规划方案

## 一、平台定位

用户在前端页面通过自然语言描述意图（如"生成一个都市爱情短剧"），平台自动完成：**剧本生成 → 角色设计 → 分镜拆解 → 分镜图生成 → 分镜视频生成 → 拼接成片** 的全流程。

---

## 二、核心Agent架构（多Agent协作）

采用 **5个核心Agent + 1个编排器** 的架构：

```
┌─────────────────────────────────────────────────┐
│                   Orchestrator                    │
│              (工作流编排 / 任务调度)                │
├─────────┬─────────┬─────────┬─────────┬─────────┤
│ Script  │Character│Storyboard│ Video  │  Video  │
│  Agent  │  Agent  │  Agent  │  Agent │ Editor  │
│ 剧本Agent│ 角色Agent│ 分镜Agent│视频Agent│ 剪辑Agent│
└─────────┴─────────┴─────────┴─────────┴─────────┘
```

| Agent | 职责 | 核心技术 |
|-------|------|----------|
| **Script Agent** | 根据用户意图生成完整剧本（场景、对白、情绪） | LLM (Claude/GPT/国产大模型) |
| **Character Agent** | 提取角色信息，生成角色设定卡（外貌、性格、风格） | LLM + 图像生成(SD/Flux) |
| **Storyboard Agent** | 将剧本拆分为分镜，生成每个镜头的描述+构图指令 | LLM + Prompt Engineering |
| **Video Agent** | 将分镜描述转为视频片段 | 可灵(Kling) / Seedance 2.0（可配置扩展） |
| **Video Editor Agent** | 拼接视频、配音、字幕、转场 | FFmpeg + TTS |
| **Orchestrator** | 管理流水线状态、错误重试、用户交互 | 状态机/DAG引擎 |

---

## 三、技术栈

### 选型决策：Java/Spring Boot

团队背景为Java开发，选择Java作为后端语言。核心原因：
- Spring Boot在异步任务、WebSocket、数据持久化、事务管理方面生态成熟
- AI模型调用本质是HTTP API，语言无关，Spring AI已覆盖主流LLM接入
- Agent编排引擎可用Spring @Async + CompletableFuture自研，逻辑清晰可控

### 技术栈明细

| 层级 | 技术选型 |
|------|----------|
| **前端** | Next.js + React + TailwindCSS + Shadcn/UI |
| **后端** | Spring Boot 3 + Spring AI + Spring WebSocket |
| **Agent编排** | 自研轻量DAG引擎（基于CompletableFuture + 状态管理） |
| **LLM** | Spring AI多模型接入，可配置扩展（见下方LLM选型章节） |
| **图像生成** | 可灵API（主力，与视频生成同源保证风格一致），可配置扩展 |
| **视频生成** | 可灵API / Seedance 2.0（可配置扩展，见视频生成章节） |
| **TTS配音** | Fish Audio（主力，支持声音克隆）/ Edge-TTS（免费兜底），可配置扩展 |
| **视频处理** | JavaCV / ffmpeg-cli-wrapper（net.bramp.ffmpeg） |
| **存储** | PostgreSQL + MinIO（对象存储） + Redis（缓存/队列） |
| **消息队列** | RabbitMQ 或 Redis Stream（异步任务调度） |
| **部署** | Docker Compose |

### 架构总览

```
┌─────────────────────────────────────────────────┐
│              Spring Boot 主服务                   │
│  ┌──────────┐  ┌──────────┐  ┌──────────────┐  │
│  │ REST API │  │ WebSocket│  │ Agent编排引擎 │  │
│  └──────────┘  └──────────┘  └──────────────┘  │
│  ┌──────────┐  ┌──────────┐  ┌──────────────┐  │
│  │项目管理   │  │任务队列   │  │ 文件/存储服务 │  │
│  └──────────┘  └──────────┘  └──────────────┘  │
└─────────┬───────────────────────────────────────┘
          │ HTTP API调用
          ├──────────────────────────────────────┐
          ▼                                      ▼
┌──────────────────┐                   ┌──────────────────┐
│   云端AI服务      │                   │  Python微服务(可选)│
│  - LLM (Claude)  │                   │  - SD图像生成      │
│  - 可灵/Runway    │                   │  - ComfyUI工作流   │
│  - TTS服务       │                   │  (仅当需要本地模型时)│
└──────────────────┘                   └──────────────────┘
```

---

## 四、LLM选型与可扩展设计

### 选型策略：主力DeepSeek + 多模型可配置扩展

不绑定单一模型，通过配置文件管理模型列表，支持随时新增/切换。

**默认主力模型：DeepSeek-V3**（中文创作能力强、性价比极高）

### 模型配置方案

通过 `application.yml` 配置模型列表，运行时可动态切换，新增模型只需加一段配置：

```yaml
# application.yml
video-agent:
  llm:
    # 模型注册列表 — 新增模型只需添加一个配置块
    models:
      deepseek-v3:
        provider: openai-compatible        # 走OpenAI兼容接口
        base-url: https://api.deepseek.com
        api-key: ${DEEPSEEK_API_KEY}
        model-name: deepseek-chat
        input-price: 1.0                   # ¥/百万token（用于成本统计）
        output-price: 2.0
      claude-sonnet:
        provider: anthropic
        api-key: ${ANTHROPIC_API_KEY}
        model-name: claude-sonnet-4-20250514
        input-price: 21.0
        output-price: 105.0
      gpt-4o:
        provider: openai
        api-key: ${OPENAI_API_KEY}
        model-name: gpt-4o
        input-price: 18.0
        output-price: 72.0
      qwen-plus:
        provider: openai-compatible
        base-url: https://dashscope.aliyuncs.com/compatible-mode
        api-key: ${QWEN_API_KEY}
        model-name: qwen-plus
        input-price: 0.8
        output-price: 2.0
      # ↓ 未来新增模型，加一段配置即可
      # deepseek-v4-flash:
      #   provider: openai-compatible
      #   base-url: https://api.deepseek.com
      #   api-key: ${DEEPSEEK_V4_KEY}
      #   model-name: deepseek-v4-flash
      #   input-price: 0.5
      #   output-price: 1.0

    # 场景路由 — 每个Agent场景使用哪个模型
    routing:
      script: deepseek-v3                # 剧本生成
      character: deepseek-v3             # 角色提取
      storyboard: deepseek-v3            # 分镜拆解
      prompt-gen: deepseek-v3            # Prompt生成
      dialog: deepseek-v3                # 用户对话
    # 高质量模式覆盖（用户可选）
    high-quality-model: claude-sonnet
    # 降级策略：主模型失败时的fallback顺序
    fallback-chain:
      - deepseek-v3
      - qwen-plus
      - gpt-4o
```

### 架构设计

```
┌──────────────────────────────────────────────┐
│            LlmRouter (路由层)                  │
│  根据场景 + 质量等级选择模型                     │
├──────────┬──────────┬──────────┬──────────────┤
│ChatClient│ChatClient│ChatClient│  ...可扩展    │
│ DeepSeek │  Claude  │  GPT-4o  │              │
├──────────┴──────────┴──────────┴──────────────┤
│         Spring AI ChatModel 统一抽象            │
├──────────┬──────────┬─────────────────────────┤
│Anthropic │ OpenAI   │ OpenAI兼容接口           │
│ Starter  │ Starter  │ (DeepSeek/Qwen/豆包/...) │
└──────────┴──────────┴─────────────────────────┘
```

### 新增模型的方式

只需两步：
1. 在 `application.yml` 的 `models` 下添加配置块（provider、base-url、api-key、model-name）
2. 在 `routing` 中指定该模型用于哪个场景（可选，不改则用默认）

代码层面无需改动，框架自动根据 `provider` 类型创建对应的 `ChatClient` Bean。

### 成本参考（单项目约10K输入+15K输出tokens）

| 模型 | 单项目成本 | 100个项目 |
|------|-----------|----------|
| DeepSeek-V3 | ~¥0.03 | ~¥3 |
| Qwen-Plus | ~¥0.3 | ~¥30 |
| GPT-4o | ~¥1.2 | ~¥120 |
| Claude Sonnet | ~¥1.6 | ~¥160 |

---

## 五、视频生成选型与可扩展设计

### 选型策略：主力可灵 + Seedance 2.0可配置扩展

与LLM同样采用配置文件驱动，新增视频生成服务只需加yml配置。

**默认主力：可灵(Kling) API**（国内直连、中文理解好、性价比高）

### 视频生成配置方案

```yaml
# application.yml
video-agent:
  video:
    models:
      kling:
        provider: kling
        api-key: ${KLING_API_KEY}
        base-url: https://api.klingai.com
        default-duration: 5           # 默认生成时长(秒)
        supports-reference: true      # 支持角色参考图
      seedance:
        provider: seedance
        api-key: ${SEEDANCE_API_KEY}
        base-url: https://api.seedance.com
        default-duration: 5
        supports-reference: true      # 支持主体一致性
      # ↓ 未来新增，加配置即可
      # sora:
      #   provider: openai-compatible
      #   api-key: ${SORA_API_KEY}
      #   base-url: https://api.openai.com/v1
    # 默认使用哪个
    default: kling
    # 高质量模式
    high-quality: seedance
    # 降级顺序
    fallback-chain:
      - kling
      - seedance
```

### 成本参考（单个分镜5秒，一个项目约15-20个分镜）

| 方案 | 单个项目成本 |
|------|-------------|
| 可灵 | ¥5-15 |
| Seedance 2.0 | 待确认定价 |

---

## 六、图像生成与TTS配置

与LLM、视频生成同样的配置文件驱动模式，新增provider只需加yml配置。

### 图像生成配置

```yaml
video-agent:
  image:
    models:
      kling:
        provider: kling
        api-key: ${KLING_API_KEY}
        supports-reference: true
      # flux:
      #   provider: flux
      #   api-key: ${FLUX_API_KEY}
      #   base-url: https://api.replicate.com
    default: kling
    fallback-chain:
      - kling
```

### TTS配音配置

```yaml
video-agent:
  tts:
    models:
      fish-audio:
        provider: fish-audio
        api-key: ${FISH_AUDIO_KEY}
        base-url: https://api.fish.audio
        supports-clone: true
      edge-tts:
        provider: edge-tts
        supports-clone: false
      # volcano:                          # 预留字节系
      #   provider: volcano
      #   api-key: ${VOLCANO_TTS_KEY}
      #   base-url: https://api.volcengine.com
    default: fish-audio
    preview: edge-tts                     # 预览模式用免费的
    fallback-chain:
      - fish-audio
      - edge-tts
```

---

## 七、核心工作流（Pipeline）

```
用户输入意图
    │
    ▼
┌──────────┐
│ 1.剧本生成 │ ← LLM生成剧本，含场景/对白/情绪
└────┬─────┘
     ▼
┌──────────┐
│ 2.角色提取 │ ← 提取角色列表，生成角色形象卡
└────┬─────┘
     ▼
┌──────────┐
│ 3.分镜拆解 │ ← 每个场景拆成N个镜头，生成画面描述
└────┬─────┘
     ▼
┌──────────┐
│ 4.分镜图生成│ ← 并行生成所有分镜的静态图
└────┬─────┘
     ▼
┌──────────┐
│ 5.分镜视频 │ ← 将分镜图+描述转为短视频片段(3-8秒)
└────┬─────┘
     ▼
┌──────────┐
│ 6.后期合成 │ ← TTS配音 + 字幕 + 转场 + 拼接
└────┬─────┘
     ▼
  成片输出
```

---

## 八、关键难点与解决方案

| 难点 | 方案 |
|------|------|
| **角色一致性** | 分阶段实施：P0用参考图+Prompt → P1用可灵Reference/Seedance主体锁定 → P2按需引入IP-Adapter |
| **视频连贯性** | 分镜间使用图生视频(img2vid)而非纯文生视频，保持帧间过渡 |
| **长视频质量** | 分段生成+拼接，每段5-8秒，控制单段质量 |
| **生成速度** | 分镜图并行生成，视频可分批异步处理 |
| **成本控制** | 用户可选择不同质量等级(预览/标清/高清)，按需调用不同模型 |

---

## 九、前端页面规划

```
首页
├── 项目列表页（我的短剧项目）
├── 创建项目页（输入意图/选择模板）
└── 项目工作台页
    ├── 左侧: 工作流进度面板（6步骤进度条）
    ├── 中央: 当前步骤的内容编辑区
    │   ├── 剧本编辑器（支持手动修改）
    │   ├── 角色卡片展示（可重新生成）
    │   ├── 分镜画板（拖拽排序）
    │   ├── 视频预览播放器
    │   └── 成片预览+导出
    └── 右侧: Agent对话面板（可与Agent交互微调）
```

---

## 十、数据模型设计

### 核心实体关系

```
Project (项目)
  │
  ├── 1:N ── Script (剧本)
  │            │
  │            └── 1:N ── Scene (场景)
  │                        │
  │                        └── 1:N ── Storyboard (分镜)
  │                                     │
  │                                     ├── 1:1 ── StoryboardImage (分镜图)
  │                                     ├── 1:1 ── StoryboardVideo (分镜视频)
  │                                     └── 1:1 ── AudioClip (配音片段)
  │
  ├── 1:N ── Character (角色)
  │            │
  │            └── 1:1 ── CharacterImage (角色形象图)
  │
  └── 1:1 ── FinalVideo (成片)
```

### 各实体关键字段

| 实体 | 关键字段 | 说明 |
|------|---------|------|
| **Project** | id, title, intent, status, qualityLevel, userId | 项目主表，status跟踪整体进度 |
| **Script** | id, projectId, content(JSON), version | 剧本内容，version支持重新生成 |
| **Scene** | id, scriptId, index, description, location, time | 场景拆分 |
| **Character** | id, projectId, name, appearance, personality, referenceImageUrl | 角色设定 |
| **Storyboard** | id, sceneId, index, cameraAngle, description, prompt | 分镜，prompt为图像/视频生成指令 |
| **StoryboardImage** | id, storyboardId, imageUrl, seed | 生成的分镜图 |
| **StoryboardVideo** | id, storyboardId, videoUrl, duration | 生成的分镜视频 |
| **AudioClip** | id, storyboardId, audioUrl, text, voiceId | TTS配音 |
| **FinalVideo** | id, projectId, videoUrl, duration | 最终成片 |

### 任务状态管理

```
PipelineTask
  - id, projectId, step(SCRIPT/CHARACTER/STORYBOARD/IMAGE/VIDEO/EDITOR),
    status(PENDING/RUNNING/SUCCESS/FAILED),
    modelUsed, costTokens, retryCount, errorMsg, createdAt, completedAt
```

### 设计要点

- 所有AI生成的资源（图片/视频/音频）只存URL，文件本身在MinIO
- 支持重新生成：每个步骤可独立重跑，新结果覆盖旧URL
- 版本管理：剧本支持多版本（重新生成时version+1，分镜关联最新版本）

---

## 十一、前端技术细节

| 层级 | 选型 |
|------|------|
| 框架 | Next.js (App Router) |
| UI组件库 | Shadcn/UI + TailwindCSS |
| 状态管理 | Zustand |
| 实时通信 | WebSocket（Spring WebSocket原生支持） |
| HTTP请求 | fetch / axios |
| 视频播放 | HTML5 Video + 自定义控件 |
| 拖拽排序 | dnd-kit（分镜画板拖拽） |

### 实时通信方案

后端执行Pipeline时通过WebSocket实时推送进度到前端：

```
前端                         后端
  │                            │
  │──── WS连接 ───────────────>│
  │                            │
  │<── "step:script, status:running" ──│
  │<── "step:script, status:done" ─────│
  │<── "step:character, status:running"│
  │<── "step:storyboard, progress:3/10"│
  │<── ...                           │
  │<── "step:editor, status:done" ────│
  │<── "finalVideoUrl: ..." ─────────│
```

---

## 十二、项目目录结构

```
video-agent/
├── frontend/                  # Next.js前端
│   ├── app/                   # App Router页面
│   ├── components/            # UI组件
│   └── lib/                   # API客户端
├── backend/                   # Spring Boot后端
│   ├── src/main/java/
│   │   └── com.videoagent/
│   │       ├── controller/    # REST API控制器
│   │       ├── websocket/     # WebSocket推送
│   │       ├── agent/         # 各Agent实现
│   │       │   ├── orchestrator/    # DAG编排引擎
│   │       │   ├── script/          # 剧本Agent
│   │       │   ├── character/       # 角色Agent
│   │       │   ├── storyboard/      # 分镜Agent
│   │       │   ├── video/           # 视频Agent
│   │       │   └── editor/          # 剪辑Agent
│   │       ├── service/       # 业务服务层
│   │       ├── model/         # 数据模型/实体
│   │       ├── repository/    # 数据访问层
│   │       ├── config/        # 配置类
│   │       └── dto/           # 数据传输对象
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── prompts/           # LLM提示词模板
│   └── pom.xml
├── docker-compose.yml
└── README.md
```

---

## 十三、开发阶段规划

| 阶段 | 内容 | 预估周期 |
|------|------|----------|
| **P0 - MVP** | 剧本生成 + 角色提取 + 分镜拆解（纯文本流程），无用户体系 | 2周 |
| **P1 - 图像** | 分镜图生成 + 角色一致性（参考图+Prompt → 可灵Reference/Seedance主体锁定） | 2周 |
| **P2 - 视频** | 分镜视频生成（可灵/Seedance） + 拼接合成 | 2-3周 |
| **P3 - 体验** | 前端工作台完善 + 实时进度 + 编辑功能 + 简单登录 + 项目列表 | 2周 |
| **P4 - 增强** | 多风格模板、配音、字幕、导出、多集连续剧支持、RBAC权限 | 2周 |

### 部署策略

| 阶段 | 部署方式 |
|------|---------|
| 开发阶段 | 本地开发机（Windows） |
| P0-P2 | 云服务器（2核4G，主要作为API网关，AI能力走云端） |
| P4+ | 如需本地模型再考虑GPU服务器 |

---

## 十四、已决策事项

- [x] 后端语言：Java / Spring Boot 3 + Spring AI
- [x] Agent编排：自研轻量DAG引擎（不依赖LangGraph/CrewAI）
- [x] AI服务调用方式：云端API为主，仅本地模型需求时起Python微服务
- [x] LLM选型：主力DeepSeek-V3，多模型可配置扩展，配置文件驱动
- [x] 视频生成：主力可灵API + Seedance 2.0，配置文件驱动可扩展
- [x] 图像生成：主力可灵API（与视频同源保证风格一致），配置文件驱动可扩展
- [x] TTS配音：主力Fish Audio + Edge-TTS免费兜底，配置文件驱动可扩展（预留字节系接入）
- [x] 角色一致性：分阶段实施（P0参考图+Prompt → P1可灵Reference/Seedance主体锁定 → P2按需IP-Adapter）
- [x] 多集连续剧：P0-P2只做单集，P4再支持多集（角色资产库 + 大纲Agent）
- [x] 用户体系：P0无用户体系 → P3简单登录+项目列表 → P4 RBAC权限
- [x] 部署环境：开发阶段本地，P0-P2普通云服务器，AI能力走云端API
- [x] 数据模型：Project → Script → Scene → Storyboard → Image/Video/Audio，任务状态独立管理
- [x] 前端：Next.js + Shadcn/UI + Zustand + WebSocket实时通信 + dnd-kit拖拽

## 十五、待讨论事项

所有规划项已讨论完毕。下一步：开始P0编码实现。
