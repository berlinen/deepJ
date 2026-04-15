# 项目五：AI 企业知识库问答系统 (ai-knowledge) — 学习目标与计划

> **定位**：AI 时代后端开发前沿实战。将大模型能力与企业私有数据结合，掌握 RAG (Retrieval-Augmented Generation) 架构，熟练使用 LangChain4j 框架。
> **预计周期**：14 天（每日 4 小时）
> **前置要求**：熟练掌握 Spring Boot，了解基本的 HTTP 调用机制，拥有大模型（如 OpenAI、Claude 等）API 访问能力。

---

## 项目背景

通用大语言模型缺乏企业的内部私有数据（员工手册、技术文档、项目资料）。为了让 AI 能够回答企业特定的问题，目前业界主流的解决方案是 RAG 技术。本项目旨在构建一个系统：上传 PDF/Word/Markdown 文档，系统将其解析并向量化存入向量数据库。当用户提问时，先通过向量检索召回相关段落，再拼接给大模型生成精准回答。

## 总体目标

完成本项目后，你必须能做到：
- 深入理解 RAG 系统的核心工作流：解析 -> 分块 -> 向量化 -> 检索 -> 生成。
- 熟练使用 `LangChain4j` 框架集成大语言模型。
- 掌握主流文档解析与文本分块（Text Chunking）策略。
- 掌握向量数据库（以 Milvus、Qdrant 或 Elasticsearch Vector 为例）的存储与检索机制。
- 实现大模型响应的 Server-Sent Events (SSE) 流式输出。
- （进阶）实现支持 MCP（模型上下文协议）或函数调用（Function Calling/Tools）的 Agent，使其具备查库、联网能力。

---

## 模块一：LangChain4j 基础与模型接入（第 1-3 天）

### 必须掌握
- **LangChain4j 架构**：`ChatLanguageModel`、`StreamingChatLanguageModel` 接口。
- **Prompt 模板机制**：`PromptTemplate` 与变量替换。
- **对话内存（Chat Memory）**：多轮对话上下文管理方案（`MessageWindowChatMemory`）。
- **流式输出（Streaming）**：理解 SSE (Server-Sent Events) 与 HTTP 长连接。

### 实战任务
```java
// 任务 1：配置并调用大语言模型（如 OpenAI 或国产兼容大模型 API）
@Configuration
public class LlmConfig {
    @Value("${llm.api-key}")
    private String apiKey;
    @Value("${llm.base-url}")
    private String baseUrl;

    // 非流式模型 Bean
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName("gpt-4o-mini") // 或 claude-3-5-sonnet 等兼容层
                .temperature(0.3)
                .build();
    }
    
    // 流式模型 Bean
    @Bean
    public StreamingChatLanguageModel streamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName("gpt-4o-mini")
                .build();
    }
}

// 任务 2：实现基于 SSE 的流式问答接口
@RestController
@RequestMapping("/api/chat")
public class ChatController {
    @Autowired
    private StreamingChatLanguageModel streamingChatModel;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestParam String message) {
        SseEmitter emitter = new SseEmitter(60000L); // 60秒超时
        
        streamingChatModel.generate(message, new StreamingResponseHandler<AiMessage>() {
            @Override
            public void onNext(String token) {
                try {
                    emitter.send(SseEmitter.event().data(token));
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            }
            @Override
            public void onComplete(Response<AiMessage> response) {
                emitter.complete();
            }
            @Override
            public void onError(Throwable error) {
                emitter.completeWithError(error);
            }
        });
        
        return emitter;
    }
}
```

---

## 模块二：文档解析与向量化入库（第 4-8 天）

### 必须掌握
- **Embedding 模型**：文本转向量的原理。使用 `EmbeddingModel`。
- **文档读取解析**：使用 `DocumentParser`（如 Apache Tika）提取 PDF、Word、Txt 内容。
- **文档分块 (Chunking)**：为什么需要分块？`DocumentSplitter` 的使用策略（固定大小、段落分割、重叠 Overlap 机制）。
- **向量数据库集成**：连接并操作 Qdrant 或 Milvus，插入 Embedding 与 Metadata（来源文件名、页码）。

### 实战任务
```java
// 任务：将上传的文档解析、分块并存入向量库
@Service
public class DocumentIngestService {
    @Autowired
    private EmbeddingModel embeddingModel;
    @Autowired
    private EmbeddingStore<TextSegment> embeddingStore; // Qdrant 或其他实现

    public void ingestDocument(File file, String docId) {
        // 1. 读取并解析文档
        Document document = FileSystemDocumentLoader.loadDocument(file.toPath());
        
        // 2. 将元数据注入文档（用于过滤检索）
        document.metadata().add("docId", docId);
        document.metadata().add("source", file.getName());

        // 3. 配置分块策略：按段落或固定字符分割，带重叠区域防止截断上下文
        DocumentSplitter splitter = DocumentSplitters.recursive(
            500, // 块大小 max tokens
            50,  // 重叠 overlap
            new OpenAiTokenizer("gpt-4o-mini") // 分词器
        );
        List<TextSegment> segments = splitter.split(document);

        // 4. 调用 Embedding 模型转化为向量
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();

        // 5. 存入向量数据库
        embeddingStore.addAll(embeddings, segments);
    }
}
```

---

## 模块三：RAG 检索增强生成链（第 9-11 天）

### 必须掌握
- **向量检索与召回**：根据用户 Query 计算 Embedding，执行 KNN 近似最近邻搜索，返回 Top-K 结果。
- **Prompt 组装策略**：构建 System Prompt，将召回的上下文文本与用户提问拼接。
- **LangChain4j AiServices**：使用 `@SystemMessage` 和声明式接口简化 RAG 流程。

### 实战任务
```java
// 任务：构建基于私有库的知识问答服务
@Service
public class KnowledgeRetrievalService {
    @Autowired
    private EmbeddingModel embeddingModel;
    @Autowired
    private EmbeddingStore<TextSegment> embeddingStore;
    @Autowired
    private ChatLanguageModel chatModel;

    public String askWithContext(String userQuery) {
        // 1. 将用户问题向量化
        Embedding queryEmbedding = embeddingModel.embed(userQuery).content();

        // 2. 从向量库检索最相关的 Top 3 文本段落
        int maxResults = 3;
        double minScore = 0.75; // 余弦相似度阈值
        List<EmbeddingMatch<TextSegment>> relevant = 
            embeddingStore.findRelevant(queryEmbedding, maxResults, minScore);

        // 3. 拼接检索到的上下文
        StringBuilder contextBuilder = new StringBuilder();
        for (EmbeddingMatch<TextSegment> match : relevant) {
            contextBuilder.append(match.embedded().text()).append("\n\n");
            // 可通过 match.embedded().metadata() 获取文档来源并记录引用
        }

        // 4. 组装 Prompt
        PromptTemplate promptTemplate = PromptTemplate.from(
            "你是一个企业的内部 AI 助手。请严格基于以下提供的信息回答用户的问题。\n" +
            "如果信息中没有答案，请直接回答'根据已知信息无法解答'，不要编造。\n\n" +
            "已知信息：\n{{context}}\n\n" +
            "用户问题：\n{{question}}"
        );

        Map<String, Object> variables = new HashMap<>();
        variables.put("context", contextBuilder.toString());
        variables.put("question", userQuery);
        Prompt prompt = promptTemplate.apply(variables);

        // 5. 调用大模型生成答案
        return chatModel.generate(prompt.toUserMessage()).content().text();
    }
}
```

---

## 模块四：Agent 与 Function Calling（第 12-14 天）

### 必须掌握
- **Tools / Function Calling**：让大模型知道应用有哪些 Java 方法可以调用。
- **Agent 执行逻辑**：LLM 决定调用方法 -> Java 执行方法 -> 将结果返给 LLM -> LLM 总结回答。
- **结合业务 API**：比如 AI 查询员工当前可用年假余额，或在 Jira 中提 Bug。

### 实战任务
```java
// 任务：定义大模型可以调用的工具，实现“查询某人年假”
@Component
public class HRTools {
    
    // @Tool 注解会将方法签名和描述注册给大模型
    @Tool("获取指定员工当前的年假余额天数")
    public int getAnnualLeaveBalance(@P("员工姓名") String employeeName) {
        // 模拟查库
        System.out.println("AI 触发了工具调用：查询 " + employeeName + " 的年假");
        if ("张三".equals(employeeName)) {
            return 5;
        }
        return 10;
    }
}

// 声明 AI 代理服务接口
@AiService
public interface HRAssistant {
    @SystemMessage("你是一个HR助手。用户询问假期时，请调用工具查询后回复。")
    String chat(String userMessage);
}

// 配合 AiServices 构建代理，注入 Tools
// HRAssistant assistant = AiServices.builder(HRAssistant.class)
//        .chatLanguageModel(chatModel)
//        .tools(new HRTools())
//        .build();
```

---

## 完成标准（自测 Checklist）

- [ ] 启动项目，能够成功调用流式接口 `/api/chat/stream`，浏览器/终端看到打字机效果。
- [ ] 能上传一份测试用的 PDF（如某产品的说明书），系统在不报错的情况下完成分块并入库。
- [ ] 针对该 PDF 的内容提问，系统能准确回答，且能打印出正确召回的相关源文段落。
- [ ] 提问一个与 PDF 完全无关或瞎编的问题，系统按照 Prompt 要求回答了“根据已知信息无法解答”。
- [ ] 测试 Agent 接口，对它说：“请帮我查一下张三还有几天年假”，后台成功打印出触发方法调用的日志，前端得到回答“张三还有 5 天”。

---

## 预期产出文件

```
projects/ai-knowledge/
├── src/main/java/com/example/ai/
│   ├── config/
│   │   ├── LlmConfig.java              # 各种模型的 Bean 注入
│   │   └── QdrantConfig.java           # 向量库连接配置
│   ├── controller/
│   │   ├── DocumentController.java     # 文档上传入库接口
│   │   └── ChatController.java         # SSE 流式问答接口
│   ├── service/
│   │   ├── DocumentIngestService.java  # 解析、分块、向量化
│   │   ├── KnowledgeRetrievalService.java # KNN 召回与 Prompt 构建
│   │   └── agent/
│   │       ├── HRTools.java            # @Tool 函数定义
│   │       └── AgentConfig.java        # AiServices 构建器
│   └── model/
│       └── ChatRequest.java
├── docker-compose.yml                  # 包含 Qdrant/Milvus 向量库环境
└── src/main/resources/
    └── application.yml                 # LLM API 密钥与代理配置
```