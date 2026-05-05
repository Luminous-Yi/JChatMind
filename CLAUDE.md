# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

JChatMind is an AI Agent system with a **Java Spring Boot backend** and a **React/TypeScript frontend**. It implements a Think-Execute (Agent Loop) cycle, tool calling, RAG via pgvector, multi-model support, and SSE real-time streaming.

## Building and Running

### Backend (`jchatmind/`)
```bash
./mvnw spring-boot:run        # Start the backend (port 8080)
./mvnw test                    # Run all tests
./mvnw test -pl . -Dtest=JChatMindV1Test  # Run a specific test class
```
Requires **Java 17** and a **PostgreSQL** database with **pgvector** extension installed. The embedding service (Ollama with BGE-M3 at `localhost:11434`) must also be running for RAG features.

### Frontend (`ui/`)
```bash
npm run dev     # Start Vite dev server (default port 5173)
npm run build   # Type-check and build
npm run lint    # ESLint
```
Uses React 19, Ant Design 6, Tailwind CSS 4, and `rolldown-vite` as the Vite replacement.

## High-Level Architecture

### Agent Loop (backend core)
The core agent is `JChatMind` (`agent/JChatMind.java`). It uses a **Think-Execute loop** with a maximum of 20 steps:
- `think()` → sends the conversation history + a decision prompt to the LLM, which may return tool calls
- `execute()` → runs the tool calls via Spring AI's `ToolCallingManager` (manual mode — `internalToolExecutionEnabled` is **false**)
- `step()` → runs one think-execute cycle; if no tool calls are returned, the agent finishes
- `run()` → orchestrates the loop until `AgentState.FINISHED` or max steps reached

Agent state diagram: `IDLE → step() → (THINKING → EXECUTING | FINISHED) → ... → FINISHED or ERROR`

### Tool System (`agent/tools/`)
Every tool implements the `Tool` interface and is annotated with `@org.springframework.ai.tool.annotation.Tool`. Tools are categorized:
- **Fixed** (`ToolType.FIXED`): automatically available to all agents (KnowledgeTools, TerminateTool)
- **Optional** (`ToolType.OPTIONAL`): configured per-agent via `allowedTools` (EmailTools, etc.)

`ToolFacadeServiceImpl` auto-discovers all `Tool` Spring beans and partitions them by type. `JChatMindFactory.buildToolCallbacks()` converts tools into Spring AI `ToolCallback` instances.

### Multi-Model Registry (`config/`)
`MultiChatClientConfig` creates named `ChatClient` beans (`deepseek-v4-flash`, `glm-4.7`). `ChatClientRegistry` is a simple Map-based registry that resolves model names to `ChatClient` instances — agents reference models by name in their config. Legacy model names (`deepseek-chat`, `glm-4.6`) are mapped to current ones.

`DeepSeekThinkingModeConfig` adds a `RestClientCustomizer` interceptor that injects `"thinking": {"type": "disabled"}` into DeepSeek v4 API requests to prevent the model from entering extended thinking mode.

### Agent Lifecycle (triggering)
1. Frontend calls `POST /api/chat-messages` with a user message
2. `ChatMessageFacadeServiceImpl.createChatMessage()` persists the message and publishes a `ChatEvent` via Spring's `ApplicationEventPublisher`
3. `ChatEventListener.handle()` runs **asynchronously** (`@Async`) — creates a `JChatMind` instance via `JChatMindFactory` and calls `run()`
4. The factory loads agent config, recent messages (as memory), resolved tools, and knowledge bases from the database

### SSE Communication
`SseServiceImpl` manages `SseEmitter` connections in a `ConcurrentHashMap` keyed by `chatSessionId`. During the agent loop, `JChatMind` persists AI-generated messages (AssistantMessage, ToolResponseMessage) and pushes them to the frontend via `SseService.send()` with type `AI_GENERATED_CONTENT`. Emitter timeout is 30 minutes.

### RAG (pgvector)
- `RagServiceImpl.embed()` calls a local Ollama service (`localhost:11434`) with BGE-M3 model to generate embeddings
- `RagServiceImpl.similaritySearch()` converts embeddings to pgvector format and calls `ChunkBgeM3Mapper.similaritySearch()` which uses `ORDER BY embedding <-> #{vectorLiteral}::vector` for cosine distance search
- `PgVectorTypeHandler` handles `float[]` ↔ pgvector conversion in MyBatis
- Documents are parsed from Markdown via flexmark, chunked, embedded, and stored in `chunk_bge_m3` table

### Frontend Architecture
- `App.tsx` wraps everything in `BrowserRouter` + `ChatSessionsProvider` context
- `AgentChatView` is the main chat interface — establishes SSE connection to `/sse/connect/{chatSessionId}`, handles message sending, and renders agent status (thinking/executing/done)
- `api/api.ts` defines all API types and functions matching backend endpoints
- `api/http.ts` is a thin fetch wrapper that handles `ApiResponse<T>` unwrapping (code 200 check) and `BASE_URL` (`http://localhost:8080/api`)
- `contexts/ChatSessionsContext.tsx` provides session list state across components

### Data Layer
- MyBatis with mapper XML files in `resources/mapper/`. All IDs are UUIDs (PostgreSQL `uuid` type, cast via `CAST(#{id} AS uuid)` in SQL).
- Entity → DTO → VO → Request/Response conversion via Converter classes. Agent config (chatOptions, allowedTools, allowedKbs) is stored as JSON in the `agents` table and deserialized in `AgentConverter`.

### Key Configuration (`application.yaml`)
- DeepSeek model: `deepseek-v4-flash`; ZhipuAI model: `glm-4.7`
- PostgreSQL: `jdbc:postgresql://localhost:5432/jchatmind`
- Document storage: `./data/documents`
- Email: QQ SMTP with authorization code

## Project Structure Notes
- `agent/examples/` — JChatMindV1 (basic chat) and JChatMindV2 (with tool calling) are educational examples showing the evolution of the agent
- `jchatmind_v2/` — appears to be a work-in-progress refactor/rewrite of the backend
- `examples/` — contains HTML example files for the frontend
