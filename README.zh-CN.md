# 戏曲文化交流平台

> 一个面向戏曲爱好者的全栈 Web 平台：基于 **RAG（检索增强生成）的 AI 戏曲知识问答**，回答引用站内剧目资料并标注出处；以及融合多路信号、**可解释的混合推荐系统**。

**语言：**[English](README.md) | 简体中文

![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen) ![Vue](https://img.shields.io/badge/Vue-3.5-42b883) ![MySQL](https://img.shields.io/badge/MySQL-8-blue) ![LLM](https://img.shields.io/badge/LLM-DeepSeek-6c5ce7)

<!-- 截图：首页个性化推荐 -->
![首页](docs/screenshots/home.png)

---

## 项目简介

中国戏曲剧种众多、剧目浩繁，但网上的资料零散，初学者很难入门。本项目把剧目库、AI 问答和社区整合在一起：

- **剧目库**：收录京剧、昆曲、越剧、黄梅戏、豫剧、川剧、晋剧、秦腔、粤剧、评剧 10 个剧种的 80 部经典剧目，每部包含分段剧情介绍、主要人物、经典唱词和资料来源。
- **AI 知识问答**：基于 RAG 的多轮问答，回答依据站内剧目资料，并标注引用了哪几段，点击即可跳转到对应剧目。
- **个性化推荐**：融合兴趣标签、剧种偏好、物品协同过滤和热度的混合推荐，并告诉用户「为什么推荐这部」。
- **社区与管理后台**：发帖、评论、点赞（含敏感词过滤）；管理后台提供数据看板与剧目、用户、帖子管理。

## 功能一览

| 模块 | 功能 |
|---|---|
| 剧目库 | 剧种筛选、关键词搜索、详情页（剧情 / 人物 / 唱词）、点赞收藏 |
| AI 问答 | 381 个知识片段上的 RAG 检索、多轮追问、SSE 流式输出、可点击的引用来源 |
| 个性化推荐 | 混合打分、每部剧目的推荐理由、喜欢 / 不感兴趣反馈闭环、多样性控制、AI 总结理由异步加载并缓存 |
| 社区 | 发帖、评论、点赞、敏感词过滤 |
| 管理后台 | 数据概览、ECharts 图表、剧目 / 用户 / 帖子管理、操作审计日志 |
| 安全 | JWT 双令牌、BCrypt 加密、图形验证码、登录失败锁定、IP 与用户级限流、密钥环境变量注入 |
| 工程化 | 55 个接口的 Swagger 文档、核心算法单元测试、Docker Compose 部署、JSON 种子数据自动导入 |

## 系统架构

```mermaid
flowchart LR
    U[浏览器] --> FE["Vue 3 单页应用<br/>Element Plus · ECharts"]
    FE -- "REST / SSE（JWT）" --> NG[Nginx]
    NG --> BE["Spring Boot 3 后端"]

    subgraph BE_INNER [后端]
        direction TB
        IC["拦截器<br/>限流 · JWT · AI 配额 · 管理员"] --> CT[Controller]
        CT --> SV[Service]
        SV --> RAG["RAG 知识库<br/>BM25 + 实体加权"]
        SV --> REC["混合推荐<br/>兴趣 · 剧种偏好 · 协同过滤 · 热度"]
        SV --> CACHE[(Caffeine 缓存)]
    end

    BE --- BE_INNER
    SV --> DB[(MySQL 8)]
    RAG --> DB
    REC --> DB
    SV -- "Chat Completions" --> LLM[DeepSeek API]
```

## 技术亮点

### 1. RAG 知识问答

大模型回答具体剧目的问题时，经常编造剧情、人物或唱词。为了让回答有依据，每次提问时先从站内剧目库检索相关资料，再交给模型作答。

```mermaid
flowchart LR
    Q[用户问题 + 对话历史] --> R{检索最相关的 5 个片段}
    R -- 未命中 --> F["拼接上一轮问题再检索<br/>（处理「她后来怎么样了」这类追问）"]
    F --> P
    R -- 命中 --> P["组装提示词：<br/>编号参考资料 + 最近 3 轮对话"]
    P --> L[DeepSeek]
    L --> A["带 [1][2] 引用标注的回答<br/>+ 可点击的来源链接"]
```

- **切分**：每部剧切成「基本信息」「每段剧情」「经典唱词」多个片段，80 部剧共 381 个片段，检索时能精确命中回答问题的那一段。
- **检索：基于汉字二元组的 BM25**。不需要分词词典，对剧名、人名这类专有名词召回稳定；检索前先去掉「什么、为什么、哪些」等疑问词。
- **实体加权**：问题中出现剧名或剧中专属人物名时，该剧所有片段加分；「公主」这类在多部剧里都出现的泛称不参与加权，避免把无关剧目拉进来。
- **噪声控制**：绝对阈值 + 相对阈值（低于最高分 50% 的丢弃）过滤弱相关片段；检索不到相关资料时，明确告诉模型「本站资料暂未收录」，让它如实说明而不是编造。
- **为什么不用向量检索**：DeepSeek 不提供 Embedding 接口；在百部剧目的规模下，BM25 准确、快速、完全可解释，也不需要额外部署向量数据库。索引常驻内存，管理员修改剧目后自动重建。

| 示例问题 | 排名第一的片段 |
|---|---|
| 《霸王别姬》中虞姬为什么自刎？ | 霸王别姬 · 剧情第 3 段 |
| 程婴为什么献出自己的儿子？ | 赵氏孤儿 · 剧情第 2 段 |
| 哪出戏几乎没有唱段，全靠武打？ | 三岔口 · 剧情第 4 段 |
| 今天天气怎么样？ | （不命中，与戏曲无关） |

<!-- 截图：AI 问答，回答下方显示引用来源 -->
![AI 问答与引用来源](docs/screenshots/ai-chat.png)

### 2. 可解释的混合推荐

每部候选剧目由四路信号综合打分：

```
得分 = 3.0 × [剧种属于用户兴趣]
     + 2.0 × 剧种偏好    （用户喜欢的剧目中该剧种所占比例）
     + 2.5 × 协同过滤相似度（被其他用户一起喜欢，余弦归一化，设上限）
     + 1.0 × 热度        （浏览量取对数后归一化）
     − 1.5 × 不感兴趣剧种占比
```

- **信号来源**：兴趣标签、收藏、点赞，以及对推荐结果的「👍 喜欢 / 不感兴趣」反馈。
- **物品协同过滤**：共现次数按 `co(i,j) / √(n_i · n_j)` 归一化，避免热门剧目霸榜。
- **过滤与多样性**：已喜欢、不感兴趣的剧目不再推荐；从得分前 18 名中按得分加权随机抽取 6 部，同剧种最多 3 部，「换一批」排除上一批。
- **可解释性**：每张卡片显示最主要的推荐理由，如「喜欢《牡丹亭》的戏迷也喜欢」「和你喜欢的《锁麟囊》同属京剧」「你关注的昆曲剧目」。
- **响应速度**：首页先用模板理由立即渲染，AI 总结理由异步获取，并按「兴趣 + 剧目组合」缓存 6 小时。

<!-- 截图：推荐卡片，显示每部推荐理由和反馈按钮 -->
![个性化推荐](docs/screenshots/recommend.png)

### 3. 安全与稳定性

- JWT 鉴权（访问令牌 + 刷新令牌），密码 BCrypt 加密存储。
- 登录、注册需要图形验证码；同一账号连续失败 5 次锁定 15 分钟。
- **限流**：登录、注册、AI 接口按 IP 限流；只有请求来自可信代理（本机或内网）时才读取代理头里的客户端 IP，伪造 `X-Forwarded-For` 无法绕过限流。
- **AI 成本控制**：AI 接口必须登录，每个账号每分钟 5 次、每天 100 次。
- 管理后台接口按角色鉴权，并通过 AOP 记录管理员操作审计日志。
- 代码中不含任何密钥：数据库密码、JWT 密钥、API Key 均通过环境变量注入，生产环境缺失任何一项都会拒绝启动。

## 技术栈

| 层级 | 技术 |
|---|---|
| 前端 | Vue 3.5、Vite、Vue Router、Element Plus、Axios、ECharts |
| 后端 | Java 17、Spring Boot 3.3、Spring Security（BCrypt）、MyBatis-Plus 3.5、jjwt、Apache HttpClient 5、Caffeine |
| AI | DeepSeek Chat Completions API（同步 + SSE 流式） |
| 数据库 | MySQL 8 |
| 文档与测试 | springdoc-openapi（Swagger UI）、JUnit 5 |
| 部署 | Docker Compose、Nginx |

## 目录结构

```
├── xiqu-backend/                    Spring Boot 后端
│   └── src/main/java/com/xiqu/xiquplatform/
│       ├── controller/              REST 接口（55 个）
│       ├── service/                 业务逻辑
│       ├── rag/                     RAG：片段切分、BM25 索引、知识库
│       ├── recommend/               混合推荐打分器
│       ├── interceptor/             JWT、限流、AI 配额、管理员鉴权
│       └── config/                  安全、缓存、OpenAPI、种子数据导入
│   └── src/main/resources/seed/operas.json   剧目数据（启动时自动导入）
├── xiqu-frontend/                   Vue 3 前端
├── xiqu.sql                         建表与初始数据（可重复执行）
└── docker-compose.yml               MySQL + 后端 + Nginx
```

## 快速开始

**环境要求：**JDK 17 及以上（推荐 17～23）、Maven 3.8+、MySQL 8、Node.js 20+；DeepSeek API Key 可选，不配置时除 AI 问答外其他功能都能正常使用。

```bash
# 1. 初始化数据库
mysql -u root -p < xiqu.sql

# 2. 启动后端（http://localhost:8081）
cd xiqu-backend
export DB_USERNAME=root
export DB_PASSWORD=<你的 MySQL 密码>
export JWT_SECRET=$(openssl rand -base64 48)
export DEEPSEEK_API_KEY=<你的 key>      # 可选
mvn spring-boot:run

# 3. 启动前端（http://localhost:5173）
cd ../xiqu-frontend
npm install
npm run dev
```

演示账号：`shary / <password>`（普通用户）、`admin / <password>`（管理员）。密码请向维护者索取。

**Docker 部署：**复制 `.env.example` 为 `.env` 并填写，然后执行 `docker compose up -d --build`，访问 http://localhost。

## 接口文档

后端启动后访问 **http://localhost:8081/swagger-ui.html**，可以查看并在线调试全部 55 个接口（生产环境默认关闭）。调用需要登录的接口时，先登录获取 `accessToken`，再填入页面右上角的 **Authorize**。

<!-- 截图：Swagger 页面 -->
![Swagger 接口文档](docs/screenshots/swagger.png)

## 测试

```bash
cd xiqu-backend
mvn test -Dtest='KnowledgeIndexTest,RecommendScorerTest'
```

核心算法写成不依赖 Spring 和数据库的纯 Java 类，可以直接单元测试：7 个测试覆盖片段切分与检索（排序、实体加权、泛称过滤、无关问题），5 个测试覆盖推荐打分（兴趣排序、排除规则、协同过滤、负反馈降权、多样性限制）。

## 数据说明

80 部剧目的介绍依据剧目通行演出本与公开资料、借助 AI 辅助整理：其中 60 部来自 JSON seed 文件、20 部来自 `xiqu.sql`，均在资料来源中注明。内容用于演示，正在逐步人工核对，欢迎指正。

## 后续计划

- 用户量增长后，改为离线计算协同过滤的共现矩阵
- 构建小规模标注问题集，量化检索的 Recall@k 并跟踪改进效果
- 有可用的 Embedding 服务后，升级为 BM25 + 向量的混合检索
- 剧种—剧目—名家关系的知识图谱可视化
