# 🎭 剧本杀智能设计系统

> **AI 驱动的剧本杀内容生成平台** — 大模型（DeepSeek / OpenAI 兼容 API）负责创意生成，多小模型负责逻辑检测与难度评分，协同调优产出完整可玩的中文剧本杀。

## ✨ 核心特性

- **大模型 + 小模型协同** — DeepSeek/OpenAI 兼容 API 生成角色、真相、时间线、线索、剧本、结局、主持手册；5 个 Java 小模型自动检测逻辑矛盾并反馈修复（最多 3 轮）
- **双模式对比** — 支持「纯大模型」与「大模型+小模型协同」两模式，可横向对比生成质量
- **实时流式进度** — SSE 推送 11 步生成进度，前端进度条实时更新，切换页面不中断
- **200 份随机灵感** — 覆盖民国、古代、现代、未来赛博朋克、中世纪、日本战国、蒸汽时代等 10+ 时代背景
- **PDF 导出** — 一键导出完整剧本 PDF（OpenPDF），中文不乱码，自动清洗 Markdown/LaTeX 标记符号
- **逻辑检测报告** — 时间线矛盾、动机一致性、线索链闭环、冗余线索、角色关系完整性 5 维度检测
- **难度雷达图** — 基于 Smile 机器学习库多维度评分，Chart.js 可视化展示

## 🏗️ 技术架构

```
┌──────────────────────────────────────────────┐
│                 前端 (Vue 3)                  │
│  Vite + Vue Router + Chart.js + SSE 流式消费 │
└──────────────────┬───────────────────────────┘
                   │ REST / SSE
┌──────────────────▼───────────────────────────┐
│             Spring Boot 3.2 (Java 17)        │
│                                                │
│  ┌──────────┐  ┌───────────────────────────┐ │
│  │ 编排服务  │  │        大模型层            │ │
│  │Orchestrator│  │ DeepSeekClient            │ │
│  │  11步流程  │  │ (OpenAI 兼容 API)         │ │
│  └─────┬─────┘  │ • 指数退避自动重试         │ │
│        │        │ • JSON 结构化输出          │ │
│        │        │ • 截断 JSON 自动修复       │ │
│        │        └───────────────────────────┘ │
│        │                                       │
│  ┌─────▼──────────────────────────────────┐  │
│  │           小模型层 (5 个检测器)          │  │
│  │ • TimelineConflictChecker  时间线矛盾   │  │
│  │ • MotiveConsistencyChecker 动机一致性   │  │
│  │ • ClueChainChecker         线索链闭环   │  │
│  │ • RedundancyChecker        冗余线索     │  │
│  │ • RelationChecker          关系完整性   │  │
│  │ • DifficultyScorer         难度评分     │  │
│  │    (Smile ML + JGraphT + TF-IDF)        │  │
│  └─────────────────────────────────────────┘  │
└──────────────────────────────────────────────┘
```

## 🚀 快速开始

### 前置要求

- JDK 17+
- Maven 3.8+
- Node.js 18+（仅前端开发需要）
- 大模型 API Key（DeepSeek 或 OpenAI 兼容接口）

### 1. 配置大模型

编辑 `src/main/resources/application.yml`：

```yaml
deepseek:
  api-key: ${DEEPSEEK_API_KEY:your-api-key}
  base-url: https://api.deepseek.com      # 或 OpenAI 兼容接口
  model: deepseek-chat
  max-tokens: 16384
  temperature: 0.8
  max-retries: 3
  json-mode: true
```

### 2. 启动后端

```bash
mvn spring-boot:run
```

### 3. 构建前端（可选，静态资源已内置）

```bash
cd frontend
npm install
npm run build        # 产物自动输出到 ../src/main/resources/static/
```

### 4. 打开浏览器

访问 `http://localhost:8080`，填写创作需求（或点"🎲 随机灵感"），点击"开始生成"。

## 📦 项目结构

```
murder-mystery-designer/
├── src/main/java/com/murder/designer/
│   ├── controller/          # REST API + PDF 导出
│   ├── service/             # 编排服务 + 存储服务
│   ├── llm/                 # 大模型层 (DeepSeekClient + 各生成器)
│   ├── smallmodel/          # 小模型层 (5 检测器 + 难度评分)
│   ├── model/               # 领域模型 (record 定义)
│   └── config/              # Spring 配置
├── src/main/resources/
│   ├── application.yml      # 应用配置
│   └── static/              # 前端构建产物（Vite）
├── frontend/                # Vue 3 前端源码
│   ├── src/
│   │   ├── views/           # 页面 (Home/Preview/History/Compare)
│   │   ├── components/      # 组件 (角色/时间线/线索卡/剧本…)
│   │   ├── composables/     # 组合式 API
│   │   ├── stores/          # Pinia 状态管理
│   │   ├── data/            # 200 份随机灵感预设
│   │   ├── types/           # TypeScript 类型定义
│   │   └── router/          # Vue Router 路由
│   └── vite.config.ts
├── 设计方案.md              # 课程设计文档
└── pom.xml                  # Maven 配置
```

## 🎮 生成流程

1. **角色设定** — 生成 N 名角色（受害者、凶手、嫌疑人）及关系网络
2. **案件真相** — 完整作案动机、手法、关键证据链
3. **时间线** — 按时间排序的案件事件序列
4. **线索卡** — 12~18 张分 3 轮发放的线索（物证 / 人证）
5. **个人剧本** — 每位角色的专属剧本（已知信息 + 秘密 + 目标 + 建议台词）
6. **结局分支** — 3~4 种结局（投出凶手 / 凶手逃脱 / 线索遗漏…）
7. **主持人手册** — 游戏流程、关键时刻、备用提示、投票指引
8. **小模型检测** — 5 维度逻辑校验 → 发现矛盾 → 回传大模型修复（最多 3 轮）
9. **难度评分** — 多维度加权评分 + 难度等级

## 📄 License

MIT