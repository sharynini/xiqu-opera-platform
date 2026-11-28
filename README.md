# Xiqu — Chinese Opera Culture Platform

> A full-stack web platform for exploring traditional Chinese opera (*xiqu*), featuring a **retrieval-augmented AI assistant** that answers questions with citations from the site's own opera library, and a **hybrid, explainable recommender system**.

**Language:** English | [简体中文](README.zh-CN.md)

![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen) ![Vue](https://img.shields.io/badge/Vue-3.5-42b883) ![MySQL](https://img.shields.io/badge/MySQL-8-blue) ![LLM](https://img.shields.io/badge/LLM-DeepSeek-6c5ce7)

<!-- Screenshot: home page with personalized recommendations -->
![Home page](docs/screenshots/home.png)

---

## Overview

Traditional Chinese opera has hundreds of regional genres and thousands of plays, but most online resources are scattered and hard for newcomers to navigate. This project brings together an opera library, an AI assistant and a community in one place:

- **Opera library** — 80 classic plays across 10 genres (Peking Opera, Kunqu, Yue Opera, Huangmei Opera, Yu Opera, Sichuan Opera, Jin Opera, Qinqiang, Cantonese Opera, Ping Opera), each with a multi-paragraph synopsis, main characters, famous lines and a source note.
- **AI knowledge assistant** — multi-turn Q&A grounded in the opera library through retrieval-augmented generation (RAG); every answer cites the passages it used, and each citation links to the original play page.
- **Personalized recommendations** — a hybrid recommender that combines interest tags, genre preference, item-based collaborative filtering and popularity, and tells the user *why* each play was recommended.
- **Community & admin** — posts, comments and likes with sensitive-word filtering; an admin console with statistics dashboards and content management.

## Key Features

| Area | Features |
|---|---|
| Opera library | Genre filters, keyword search, detail pages with synopsis / characters / famous lines, likes and favorites |
| AI assistant | RAG over 381 knowledge chunks, multi-turn follow-up questions, streaming output (SSE), clickable source citations |
| Recommendation | Hybrid scoring, explainable per-item reasons, like / "not interested" feedback loop, diversity control, async AI summary with caching |
| Community | Posts, comments, likes, sensitive-word filtering |
| Admin | Data overview, ECharts dashboards, play / user / post management, audit log |
| Security | JWT access + refresh tokens, BCrypt passwords, image captcha, login lockout, IP and per-user rate limiting, secrets injected via environment variables |
| Engineering | OpenAPI / Swagger docs for 55 endpoints, unit tests for core algorithms, Docker Compose deployment, JSON-based seed data import |

## Architecture

```mermaid
flowchart LR
    U[Browser] --> FE["Vue 3 SPA<br/>Element Plus · ECharts"]
    FE -- "REST / SSE (JWT)" --> NG[Nginx]
    NG --> BE["Spring Boot 3 API"]

    subgraph BE_INNER [Backend]
        direction TB
        IC["Interceptors<br/>rate limit · JWT · AI quota · admin"] --> CT[Controllers]
        CT --> SV[Services]
        SV --> RAG["RAG knowledge base<br/>BM25 + entity boost"]
        SV --> REC["Hybrid recommender<br/>interest · genre · item-CF · popularity"]
        SV --> CACHE[(Caffeine cache)]
    end

    BE --- BE_INNER
    SV --> DB[(MySQL 8)]
    RAG --> DB
    REC --> DB
    SV -- "chat completions" --> LLM[DeepSeek API]
```

## Technical Highlights

### 1. Retrieval-Augmented Q&A (RAG)

LLMs often make up plots, characters or lyrics when asked about specific operas. To keep answers grounded, the assistant retrieves relevant passages from the site's own library before calling the model.

```mermaid
flowchart LR
    Q[User question + chat history] --> R{Retrieve top-5 chunks}
    R -- no hit --> F["Retry with the previous question<br/>(handles follow-ups like 'what happened to her later?')"]
    F --> P
    R -- hits --> P["Build prompt:<br/>numbered references + last 3 rounds of history"]
    P --> L[DeepSeek]
    L --> A["Answer with [1][2] citations<br/>+ clickable source links"]
```

- **Chunking.** Each play is split into a *basic-info* chunk, one chunk per synopsis paragraph and a *famous-lines* chunk — 381 chunks in total for 80 plays — so retrieval can pinpoint the exact paragraph that answers a question.
- **Retrieval: BM25 over Chinese character bigrams.** This needs no word-segmentation dictionary and works well for proper nouns such as play titles and character names. Question words (*what / why / which…*) are stripped from the query first.
- **Entity boost.** When the question mentions a play title or a unique character name, all chunks of that play get a score boost. Generic titles that appear in many plays (e.g. "princess") are excluded so they don't pull in unrelated plays.
- **Noise control.** An absolute threshold plus a relative cut-off (50% of the top score) drops weakly related chunks; when nothing is relevant, the model is told explicitly that the library has no material and must say so instead of guessing.
- **Why not vector search?** The LLM provider offers no embedding API, and at the scale of hundreds of plays BM25 is accurate, fast, fully explainable and needs no extra infrastructure. The index sits in memory and is rebuilt automatically whenever an admin edits a play.

| Example question | Top retrieved chunk |
|---|---|
| *Why did Yu Ji take her own life in Farewell My Concubine?* | Farewell My Concubine · plot ¶3 |
| *Why did Cheng Ying give up his own son?* | The Orphan of Zhao · plot ¶2 |
| *Which play has almost no singing, only martial arts?* | Crossroads (San Cha Kou) · plot ¶4 |
| *What's the weather like today?* | *(no chunk — off-topic)* |

<!-- Screenshot: AI chat showing citations under the answer -->
![AI assistant with citations](docs/screenshots/ai-chat.png)

### 2. Hybrid, Explainable Recommendation

Each candidate play receives a score from four signals:

```
score = 3.0 · [genre ∈ user interests]
      + 2.0 · genre-affinity      (share of the user's liked plays in this genre)
      + 2.5 · item-CF similarity  (co-liked by other users, cosine-normalized, capped)
      + 1.0 · popularity          (log-scaled view count)
      − 1.5 · disliked-genre share
```

- **Signals** come from interest tags, favorites, likes, and explicit feedback on recommendations (👍 / "not interested").
- **Item-based collaborative filtering** uses co-occurrence normalized as `co(i,j) / √(n_i · n_j)`, so very popular plays don't dominate.
- **Filtering & diversity.** Already-liked and disliked plays are excluded; six plays are drawn by score-weighted sampling from the top 18, with at most 3 per genre, and "Refresh" excludes the previous batch.
- **Explainability.** Each card shows the strongest reason, e.g. *"Fans of The Peony Pavilion also like this"*, *"Same genre as The Jewel Pouch, which you liked"*, or *"From Kunqu, which you follow"*.
- **Latency.** The home page renders immediately with template text; the LLM-written summary is fetched asynchronously and cached for 6 hours per (interests, play set) combination.

<!-- Screenshot: recommendation cards with per-item reasons and feedback buttons -->
![Recommendations](docs/screenshots/recommend.png)

### 3. Security & Robustness

- JWT authentication with access / refresh tokens; passwords hashed with BCrypt.
- Image captcha on login and registration, plus login lockout after repeated failures.
- **Rate limiting:** per-IP limits on login / registration / AI endpoints; the client IP is read from proxy headers *only* when the request comes from a trusted proxy (loopback or private network), so spoofed `X-Forwarded-For` headers cannot bypass the limit.
- **AI cost control:** the AI endpoints require login and enforce a per-user quota (5 requests / minute, 100 / day).
- Role-based access to the admin API, with an AOP-based audit log of admin operations.
- No secrets in the codebase: database password, JWT secret and API key are injected through environment variables; production refuses to start if any is missing.

## Tech Stack

| Layer | Technologies |
|---|---|
| Frontend | Vue 3.5, Vite, Vue Router, Element Plus, Axios, ECharts |
| Backend | Java 17, Spring Boot 3.3, Spring Security (BCrypt), MyBatis-Plus 3.5, jjwt, Apache HttpClient 5, Caffeine |
| AI | DeepSeek Chat Completions API (sync + SSE streaming) |
| Data | MySQL 8 |
| Docs & tests | springdoc-openapi (Swagger UI), JUnit 5 |
| Deployment | Docker Compose, Nginx |

## Project Structure

```
├── xiqu-backend/                    Spring Boot API
│   └── src/main/java/com/xiqu/xiquplatform/
│       ├── controller/              REST controllers (55 endpoints)
│       ├── service/                 business logic
│       ├── rag/                     RAG: chunk builder, BM25 index, knowledge base
│       ├── recommend/               hybrid recommendation scorer
│       ├── interceptor/             JWT, rate limit, AI quota, admin
│       └── config/                  security, cache, OpenAPI, seed data loader
│   └── src/main/resources/seed/operas.json   opera data (imported on startup)
├── xiqu-frontend/                   Vue 3 SPA
├── xiqu.sql                         schema + initial data (idempotent)
└── docker-compose.yml               MySQL + backend + Nginx
```

## Getting Started

**Prerequisites:** JDK 17+ (17–23 recommended), Maven 3.8+, MySQL 8, Node.js 20+, and a DeepSeek API key (optional — every feature except the AI assistant works without it).

```bash
# 1. Database
mysql -u root -p < xiqu.sql

# 2. Backend (http://localhost:8081)
cd xiqu-backend
export DB_USERNAME=root
export DB_PASSWORD=<your-mysql-password>
export JWT_SECRET=$(openssl rand -base64 48)
export DEEPSEEK_API_KEY=<your-key>      # optional
mvn spring-boot:run

# 3. Frontend (http://localhost:5173)
cd ../xiqu-frontend
npm install
npm run dev
```

Demo accounts: `shary / <password>` (user), `admin / <password>` (admin). Contact the maintainer for credentials.

**Docker:** copy `.env.example` to `.env`, fill in the values, then run `docker compose up -d --build` and open http://localhost.

## API Documentation

With the backend running, open **http://localhost:8081/swagger-ui.html** to browse and try all 55 endpoints (disabled by default in production). To call authenticated endpoints, log in to get an `accessToken` and paste it into **Authorize**.

<!-- Screenshot: Swagger UI -->
![Swagger UI](docs/screenshots/swagger.png)

## Testing

```bash
cd xiqu-backend
mvn test -Dtest='KnowledgeIndexTest,RecommendScorerTest'
```

The core algorithms are written as plain Java classes with no Spring or database dependency, so they can be unit-tested directly: 7 tests cover chunking and retrieval (ranking, entity boosting, generic-name filtering, off-topic queries), and 5 cover recommendation scoring (interest ranking, exclusion, collaborative filtering, dislike penalty, diversity limits).

## Data Notes

The 80 play descriptions were compiled from commonly performed versions and public materials with AI assistance: 60 come from the JSON seed file and 20 from `xiqu.sql`, each carrying a source note. They are intended for demonstration and are being reviewed manually; corrections are welcome.

## Roadmap

- Offline co-occurrence computation for collaborative filtering as the user base grows
- A small labeled question set to measure retrieval recall@k and track improvements
- Hybrid retrieval (BM25 + embeddings) once an embedding service is available
- Knowledge-graph view linking genres, plays and performers
