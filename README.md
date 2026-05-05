# JChatMind

AI 智能体助手 —— 基于 Java Spring Boot 的 AI Agent 系统，实现 Think-Execute 循环、工具调用、RAG 知识库检索、多模型切换和 SSE 实时推送。

## 架构概览

```
┌─────────────┐     SSE      ┌──────────────────────────────────┐
│   React 前端  │ ◄────────── │        Spring Boot 后端           │
│  (ui/)       │             │                                  │
└─────────────┘             │  Agent Loop (Think → Execute)    │
                             │  ├─ 工具调用框架 (可扩展)          │
                             │  ├─ RAG 知识库 (pgvector)         │
                             │  ├─ 多模型注册表 (DeepSeek/智谱)   │
                             │  └─ SSE 实时推送                  │
                             └──────────────────────────────────┘
```

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3, Spring AI |
| 数据库 | PostgreSQL + pgvector |
| ORM | MyBatis |
| 大模型 | DeepSeek V4, 智谱 GLM-4.7 |
| 向量模型 | BGE-M3 (Ollama) |
| 前端 | React 19, Ant Design 6, Tailwind CSS 4 |
| 构建 | Maven (后端), rolldown-vite (前端) |

## 环境要求

- **Java 17+**
- **PostgreSQL** 数据库，需安装 **pgvector** 扩展
- **Ollama** 运行 BGE-M3 嵌入模型（用于 RAG）
- **Node.js 18+**（前端）

## 快速开始

### 1. 克隆项目

```bash
git clone <repo-url>
cd JChatMind
```

### 2. 配置后端

将配置模板复制为实际配置文件，并填入你的密钥：

```bash
cp jchatmind/src/main/resources/application-dev.yaml jchatmind/src/main/resources/application.yaml
```

编辑 `application.yaml`，替换以下占位符：

```yaml
# 数据库连接
spring.datasource.url: jdbc:postgresql://localhost:5432/jchatmind
spring.datasource.username: root
spring.datasource.password: 你的数据库密码

# 邮箱（用于邮件发送功能）
spring.mail.username: 你的邮箱@qq.com
spring.mail.password: 你的邮箱授权码

# 大模型 API Key
spring.ai.deepseek.api-key: 你的DeepSeek_API_Key
spring.ai.zhipuai.api-key: 你的智谱_API_Key

# 嵌入服务（RAG）
rag.ollama.base-url: http://localhost:11434
```

### 3. 初始化数据库

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

启动后端后，MyBatis 会自动根据 mapper XML 中的 SQL 初始化表结构。

### 4. 启动嵌入服务（RAG 需要）

```bash
ollama pull bge-m3
ollama serve
```

### 5. 启动后端

```bash
cd jchatmind
./mvnw spring-boot:run
```

后端运行在 `http://localhost:8080`。

### 6. 启动前端

```bash
cd ui
npm install
npm run dev
```

前端运行在 `http://localhost:5173`。

## 项目结构

```
JChatMind/
├── jchatmind/                  # 后端 Spring Boot 项目
│   └── src/main/java/com/kama/jchatmind/
│       ├── agent/              # Agent 核心（Loop、工具、状态机）
│       │   ├── JChatMind.java          # Think-Execute 循环
│       │   ├── JChatMindFactory.java   # Agent 工厂
│       │   └── tools/                  # 工具实现
│       ├── config/             # 配置（多模型注册、SSE）
│       ├── service/            # 业务服务（RAG、邮件、SSE）
│       ├── controller/         # REST API
│       ├── mapper/             # MyBatis Mapper
│       └── model/              # DTO / Entity / VO
├── ui/                         # 前端 React 项目
│   └── src/
│       ├── components/         # UI 组件
│       ├── contexts/           # React Context
│       └── api/                # API 调用层
├── examples/                   # 前端示例页面
└── jchatmind_v2/               # 重构中的 v2 版本（开发中）
```

## 核心特性

- **Think-Execute 循环**：多轮规划 + 多轮工具调用 + 状态机（THINKING / EXECUTING / DONE / ERROR）
- **可扩展工具系统**：工具自动注册，固定工具 / 可选工具分类管理
- **RAG 知识库**：Markdown 解析分块 → BGE-M3 嵌入 → pgvector 相似度检索
- **多模型切换**：注册表模式管理 DeepSeek / 智谱等多模型实例
- **SSE 实时推送**：Agent 执行状态实时推送到前端

## License

MIT
