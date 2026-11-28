# AskMyDocs — Complete End-to-End Development Roadmap

This is the roadmap I recommend following from an empty repository to a completed, tested, resume-ready application.

I've organized it into 8 implementation phases, covering the entire project. Every phase specifies:

- What you need to do.
- Which technologies to use.
- Which files and folders to create.
- Which APIs and features to implement.
- What the completed phase should deliver.
- How to verify that it works before moving forward.

The roadmap follows your fixed stack and keeps the implementation within approximately 4–5 weeks of part-time development.

# Project completion target

# 8

Development phases

# 5

Weeks maximum

# 3

Database tables

# 2

Backend services

Final deliverable: A working multi-user PDF-based RAG application with authentication, document ingestion, semantic retrieval, LLM generation, SSE streaming, citations, testing and documentation.

## 1. Overall development sequence

First, understand how the eight phases fit together.

1. Phase 1 — Project foundation and infrastructure

   Repository, Docker, PostgreSQL, pgvector, Redis, environment configuration.

   Foundation
2. Phase 2 — Database and authentication

   Database migrations, Spring Security, BCrypt, JWT, React authentication.

   Application backend
3. Phase 3 — Document management

   PDF upload, storage, listing, status, deletion, ownership, document UI.

   Document features
4. Phase 4 — PDF ingestion and embedding pipeline

   PyMuPDF, page preservation, chunking, Sentence Transformers, vector storage.

   Ingestion pipeline
5. Phase 5 — Semantic retrieval and answer generation

   Cosine similarity SQL, pgvector search, context construction, LLM, citations and refusal.

   Core RAG
6. Phase 6 — SSE gateway and complete frontend

   Spring Boot SSE, FastAPI streaming, React chat interface, clickable citations.

   Complete application
7. Phase 7 — Testing, evaluation and reliability

   Unit tests, integration tests, user isolation, Recall\@5, failure handling.

   Quality assurance
8. Phase 8 — Cleanup, documentation and finalization

   README, diagrams, API documentation, Docker verification, repository cleanup.

   Final delivery

### Suggested weekly distribution

| Week   | Phases  | Primary outcome                    |
| ------ | ------- | ---------------------------------- |
| Week 1 | 1 and 2 | Infrastructure and authentication  |
| Week 2 | 3 and 4 | Document management and ingestion  |
| Week 3 | 5       | Working RAG pipeline               |
| Week 4 | 6       | Complete application and demo      |
| Week 5 | 7 and 8 | Testing, cleanup and documentation |

Week 5 is a hardening week. Do not leave core RAG functionality or frontend integration until then.

# Phase 1 — Project foundation and infrastructure



Start here

&#x20;Estimated: 1–2 days



Objective: Set up the repository, development environment and infrastructure before implementing application features.

### 1.1 Create the monorepo

Create the following repository:

```
askmydocs/
│
├── frontend/
├── backend/
│   └── spring-boot/
│
├── rag-service/
│
├── infrastructure/
│
├── docs/
│
├── evaluation/
│
├── .env.example
├── .gitignore
└── README.md
```

Initially, these directories can be empty.

Technologies: Git, React with Vite, Java, Spring Boot, Python, FastAPI.

### 1.2 Initialize the frontend

Inside `frontend/`:

Create the React application using Vite and JavaScript.

Install the minimum necessary dependencies:

- React
- React Router
- An HTTP client, either native `fetch` or Axios

Create:

```
frontend/
├── src/
│   ├── api/
│   ├── components/
│   ├── features/
│   ├── hooks/
│   ├── pages/
│   ├── utils/
│   ├── App.jsx
│   └── main.jsx
│
├── package.json
└── Dockerfile
```

Do not start designing the complete frontend yet.

### 1.3 Initialize Spring Boot

Create the Spring Boot application inside:

```
backend/spring-boot/
```

Select the following dependencies:

| Dependency        | Purpose                          |
| ----------------- | -------------------------------- |
| Spring Web        | REST APIs                        |
| Spring Security   | Authentication and authorization |
| Spring Data JPA   | Database operations              |
| PostgreSQL Driver | PostgreSQL connectivity          |
| Flyway            | Database migrations              |
| Validation        | Request validation               |
| Spring Data Redis | Redis connectivity               |

Create the initial package structure:

```
com.askmydocs/
├── auth/
├── config/
├── documents/
├── qa/
├── ragclient/
├── ratelimit/
└── common/
```

Do not implement authentication or business logic yet.

### 1.4 Initialize FastAPI

Inside `rag-service/`, create the Python environment and install the initial dependencies:

| Package                  | Purpose                    |
| ------------------------ | -------------------------- |
| fastapi                  | Python API framework       |
| uvicorn                  | ASGI server                |
| pymupdf                  | PDF extraction             |
| langchain-text-splitters | Text chunking              |
| sentence-transformers    | Local embeddings           |
| psycopg                  | PostgreSQL connectivity    |
| pgvector                 | Vector integration         |
| Pydantic                 | Request validation         |
| HTTPX                    | HTTP communication/testing |
| LLM provider SDK         | Hosted generation          |

Create:

```
rag-service/
├── app/
│   ├── api/
│   ├── services/
│   ├── db/
│   ├── schemas/
│   ├── config.py
│   └── main.py
│
├── tests/
├── requirements.txt
└── Dockerfile
```

### 1.5 Configure Docker Compose

Create:

```
infrastructure/docker-compose.yml
```

Configure these five containers:

| Container   | Image/application        |
| ----------- | ------------------------ |
| frontend    | React application        |
| spring-boot | Your Java backend        |
| rag-service | Your FastAPI application |
| postgres    | PostgreSQL with pgvector |
| redis       | Redis                    |

Configure:

- PostgreSQL persistent volume.
- PDF storage volume.
- Internal Docker network.
- Environment variables.
- Container health checks.
- Backend service dependencies.

Use a shared PDF volume:

```
Spring Boot: Read/write
FastAPI: Read-only
```

The frontend communicates with Spring Boot. FastAPI is only accessible inside the internal Docker network.

### 1.6 Environment configuration

Create `.env.example` at the repository root.

Include variables for:

```
# Database
POSTGRES_DB
POSTGRES_USER
POSTGRES_PASSWORD
POSTGRES_HOST
POSTGRES_PORT

# Redis
REDIS_HOST
REDIS_PORT

# Spring Boot
JWT_SECRET
JWT_EXPIRATION_SECONDS
INTERNAL_SERVICE_KEY
DOCUMENT_STORAGE_PATH

# FastAPI
DATABASE_URL
INTERNAL_SERVICE_KEY
EMBEDDING_MODEL_NAME
RAG_MIN_SIMILARITY
MAX_UPLOAD_SIZE_MB
MAX_PDF_PAGES

# LLM
LLM_API_KEY
LLM_MODEL_NAME
LLM_BASE_URL
```

Use service-specific variables where appropriate. Never commit actual credentials.

### Phase 1 completion checklist

- Monorepo created.
- React initializes successfully.
- Spring Boot starts successfully.
- FastAPI starts successfully.
- PostgreSQL starts with pgvector available.
- Redis starts successfully.
- Docker Compose starts the services.
- Spring Boot can connect to PostgreSQL and Redis.
- FastAPI can connect to PostgreSQL.
- Both backend services can communicate over the internal network.
- PDF volume is accessible by both backends.
- `.env.example` and `.gitignore` are configured.

Deliverable: A working development environment with all five application and infrastructure components running.

# Phase 2 — Database and authentication



Application backend

&#x20;Estimated: 3–4 days



Objective: Implement the database schema and secure user authentication.

This phase establishes the foundation for every user-specific operation later.

## 2.1 Database schema and migrations

Spring Boot owns database schema migrations.

Create:

```
backend/spring-boot/src/main/resources/
└── db/
    └── migration/
        ├── V1__create_users.sql
        ├── V2__create_documents.sql
        └── V3__create_document_chunks.sql
```

Implement the following tables:

`users`

- UUID primary key.
- Email.
- Password hash.
- Created timestamp.
- Unique email constraint.

`documents`

- UUID primary key.
- Owner ID.
- Original filename.
- Storage key.
- Content type.
- File size.
- Processing status.
- Page count.
- Chunk count.
- Error message.
- Created and updated timestamps.

`document_chunks`

- Primary key.
- Document ID.
- Chunk index.
- Original page number.
- Chunk text.
- `VECTOR(384)` embedding.
- Created timestamp.

Add:

- Foreign keys.
- Appropriate uniqueness constraints.
- Status check constraint.
- Ownership indexes.
- Document chunk indexes.

Enable pgvector through the migration.

Do not create the HNSW index yet.

## 2.2 Implement Spring Boot authentication

Create the following files:

```
auth/
├── AuthController.java
├── AuthService.java
├── UserRepository.java
├── User.java
├── dto/
│   ├── RegisterRequest.java
│   ├── LoginRequest.java
│   ├── AuthResponse.java
│   └── UserResponse.java
└── security/
    ├── JwtService.java
    ├── JwtAuthenticationFilter.java
    └── CustomUserDetailsService.java
```

Create configuration files:

```
config/
├── SecurityConfig.java
├── CorsConfig.java
└── RedisConfig.java
```

Implement the features in this order:

1. User registration.
2. Email and password validation.
3. BCrypt password hashing.
4. User persistence.
5. User login.
6. Password verification.
7. JWT generation.
8. JWT validation.
9. Protected endpoint authentication.
10. Current-user endpoint.

### Required endpoints

| Method | Endpoint             | Feature                |
| ------ | -------------------- | ---------------------- |
| POST   | `/api/auth/register` | Register               |
| POST   | `/api/auth/login`    | Login                  |
| GET    | `/api/auth/me`       | Get authenticated user |

## 2.3 Global error handling

Create:

```
common/
├── GlobalExceptionHandler.java
├── ApiErrorResponse.java
└── exceptions/
```

Handle common errors:

- Invalid request.
- Validation failure.
- Duplicate email.
- Invalid credentials.
- Expired JWT.
- Unauthorized requests.
- Unexpected server errors.

Use consistent JSON error responses.

## 2.4 Implement React authentication

Create:

```
frontend/src/
├── api/
│   ├── http.js
│   └── authApi.js
│
├── features/
│   └── auth/
│       ├── AuthContext.jsx
│       └── ProtectedRoute.jsx
│
├── pages/
│   ├── LoginPage.jsx
│   └── RegisterPage.jsx
│
└── components/
    └── auth/
```

Implement:

- Registration page.
- Login page.
- Authentication state.
- Token handling.
- Protected routes.
- Logout.
- Current-user retrieval.

For the initial portfolio application, a simple bearer token implementation is sufficient. Understand that storing JWTs in local storage has XSS-related risks; do not present it as a production security solution.

### Phase 2 completion checklist

- All database migrations execute successfully.
- All three tables exist.
- pgvector column is correctly configured.
- User registration works.
- Passwords are BCrypt-hashed.
- Login works.
- JWT is generated.
- Protected endpoints reject invalid tokens.
- `/api/auth/me` returns the correct user.
- React registration works.
- React login works.
- Logout works.
- Authentication tests are implemented.

Deliverable: A fully working authentication system with database-backed user accounts.

# Phase 3 — Document management



Document features

&#x20;Estimated: 3–4 days



Objective: Allow authenticated users to upload, view and delete PDF documents.

At the end of this phase, document management should work even though the actual RAG processing is not yet implemented.

## 3.1 Implement the Spring Boot document module

Create:

```
documents/
├── DocumentController.java
├── DocumentService.java
├── DocumentRepository.java
├── Document.java
├── DocumentStatus.java
├── DocumentStorageService.java
├── DocumentOwnershipService.java
└── dto/
    ├── DocumentResponse.java
    ├── DocumentStatusResponse.java
    └── DocumentUploadResponse.java
```

### Feature A — PDF upload

Implement:

```
POST /api/documents
```

Tasks:

1. Accept multipart PDF upload.
2. Check user authentication.
3. Check file extension and MIME type.
4. Validate PDF signature and basic file integrity where practical.
5. Check maximum file size.
6. Generate a document UUID.
7. Generate a safe storage key.
8. Create a document database record.
9. Save the file in persistent storage.
10. Initiate internal FastAPI ingestion.
11. Return the document ID and `PENDING` status.

Use generated storage keys instead of using original filenames as file paths.

For example:

```
Original filename:
Operating_Systems.pdf

Storage key:
72c0a911-....pdf
```

At this stage, FastAPI can expose a temporary ingestion stub that returns `202 Accepted`. The actual processing comes in Phase 4.

Create:

```
ragclient/RagServiceClient.java
```

This will be responsible for calling FastAPI.

### Feature B — Document listing

Implement:

```
GET /api/documents
```

Return only documents belonging to the authenticated user.

### Feature C — Document details and status

Implement:

```
GET /api/documents/{id}
GET /api/documents/{id}/status
```

Verify ownership before returning document information.

### Feature D — Document deletion

Implement:

```
DELETE /api/documents/{id}
```

Tasks:

- Verify ownership.
- Delete the document record.
- Cascade-delete its chunks.
- Remove the original PDF from storage.
- Ensure deleted documents cannot be retrieved.

Remember that filesystem operations and database transactions are not atomic. Implement cleanup carefully so an already-deleted document cannot become accessible again.

### Feature E — PDF access

Implement:

```
GET /api/documents/{id}/file
```

Return the original PDF only after checking document ownership.

This endpoint will be used by the citation feature in Phase 6.

## 3.2 Implement the FastAPI internal API skeleton

Create:

```
rag-service/app/
├── api/
│   └── internal.py
│
└── schemas/
    └── document.py
```

Implement:

```
POST /internal/documents/{id}/ingest
GET /internal/health
```

Tasks:

- Verify `X-Internal-Service-Key`.
- Fetch document metadata from PostgreSQL.
- Validate that the document exists.
- Read the storage key.
- Return an accepted response.

In this phase, you do not need actual extraction or embedding generation.

## 3.3 Implement React document management

Create:

```
frontend/src/
├── api/
│   └── documentApi.js
│
├── features/
│   └── documents/
│       ├── DocumentList.jsx
│       ├── DocumentCard.jsx
│       ├── DocumentUpload.jsx
│       ├── DocumentStatus.jsx
│       └── useDocuments.js
│
└── pages/
    └── DocumentsPage.jsx
```

Implement:

- Document list.
- PDF upload interface.
- Upload validation and progress.
- Processing status display.
- Document deletion.
- Empty document state.
- Error and loading states.

Use polling for documents that have `PENDING` or `PROCESSING` status. Stop polling when all documents reach terminal statuses.

### Phase 3 completion checklist

- PDF upload works.
- Invalid formats are rejected.
- Oversized files are rejected.
- Files are stored in persistent storage.
- Database records are created.
- Document listing works.
- Document status works.
- Document deletion works.
- Original PDF access works.
- User A cannot view User B's documents.
- User A cannot delete User B's documents.
- React document management works.

Deliverable: A working multi-user PDF document management application.

# Phase 4 — PDF ingestion and embedding pipeline



Core RAG: Ingestion

&#x20;Estimated: 3–4 days



Objective: Convert uploaded PDFs into page-preserved text chunks and store their embeddings in pgvector.

This is your first major RAG implementation phase.

All core processing logic will live in FastAPI.

## 4.1 Configure FastAPI database access

Create:

```
rag-service/app/db/
├── connection.py
└── queries.py
```

Use PostgreSQL through `psycopg` and the pgvector Python adapter.

Tasks:

- Configure database connection pooling.
- Register vector adaptation.
- Implement basic query helpers.
- Implement transactional operations.
- Verify access to the Flyway-created tables.

Do not create a second database schema or migration system inside FastAPI.

## 4.2 Implement PDF extraction

Create:

```
rag-service/app/services/
└── extraction.py
```

Use PyMuPDF.

Tasks:

1. Read the original PDF using its storage key.
2. Open the PDF.
3. Iterate through each page.
4. Extract text.
5. Normalize unnecessary whitespace.
6. Preserve one-based page numbers.
7. Return page-level extracted content.

Expected internal representation:

```
[
    {
        "page_number": 1,
        "text": "..."
    },
    {
        "page_number": 2,
        "text": "..."
    }
]
```

Also handle:

- Invalid PDFs.
- Corrupted files.
- Empty PDFs.
- Scanned PDFs without extractable text.
- Maximum page limits.

OCR is not supported.

## 4.3 Implement chunking

Create:

```
rag-service/app/services/
└── chunking.py
```

Use LangChain's `RecursiveCharacterTextSplitter`.

Initial configuration:

```
CHUNK_SIZE = 800
CHUNK_OVERLAP = 120
```

Tasks:

- Receive page-level text.
- Split each page independently.
- Preserve page number for every chunk.
- Generate a sequential chunk index.
- Remove empty chunks.

Expected representation:

```
[
    {
        "chunk_index": 0,
        "page_number": 1,
        "content": "..."
    },
    {
        "chunk_index": 1,
        "page_number": 1,
        "content": "..."
    },
    {
        "chunk_index": 2,
        "page_number": 2,
        "content": "..."
    }
]
```

Test that overlap works and page metadata is correct.

## 4.4 Implement embedding generation

Create:

```
rag-service/app/services/
└── embeddings.py
```

Use:

```
sentence-transformers/all-MiniLM-L6-v2
```

Tasks:

1. Load model at application startup.
2. Generate embeddings in batches.
3. Normalize embeddings consistently.
4. Verify vector dimensions.
5. Handle model initialization and inference failures.

Important: Do not repeatedly load the model during document processing.

## 4.5 Implement vector storage

Create:

```
rag-service/app/db/
└── chunk_repository.py
```

Implement:

- Insert chunks.
- Insert corresponding embeddings.
- Store page numbers.
- Preserve chunk ordering.
- Use transactions.
- Handle duplicate chunk insertion appropriately.

One document's chunk insertion should either succeed completely or fail without leaving partial chunks.

## 4.6 Implement the ingestion orchestration

Create:

```
rag-service/app/services/
└── ingestion.py
```

This function coordinates everything:

```
Ingestion
    |
    v
Update status: PROCESSING
    |
    v
Extract PDF text
    |
    v
Chunk extracted text
    |
    v
Generate embeddings
    |
    v
Store chunks and vectors
    |
    v
Update status: READY
```

When something fails:

```
Processing error
    |
    v
Rollback incomplete chunk insertion
    |
    v
Update status: FAILED
    |
    v
Save safe error message
```

Use FastAPI's `BackgroundTasks` to start the processing after returning `202 Accepted`.

Do not add a message broker.

## 4.7 Connect ingestion with Spring Boot

Now replace the temporary FastAPI ingestion stub from Phase 3.

The complete sequence should be:

```
React
  |
  v
Spring Boot: Upload
  |
  v
Save PDF + Create document row
  |
  v
FastAPI: /internal/documents/{id}/ingest
  |
  v
Background ingestion
  |
  v
PostgreSQL: Store chunks and embeddings
  |
  v
Document status = READY
  |
  v
React updates status
```

### Phase 4 completion checklist

- PDF extraction works.
- Original page numbers are preserved.
- Chunking works.
- Chunk overlap works.
- Page metadata stays attached to chunks.
- Local embedding model loads correctly.
- Embeddings contain 384 dimensions.
- Vector insertion works.
- Database transactions prevent partial insertion.
- Document status moves through the correct states.
- Invalid and empty PDFs become `FAILED`.
- Spring Boot successfully triggers ingestion.
- React displays the final processing status.

Deliverable: Every successfully uploaded PDF can be converted into stored chunks and embeddings.

# Phase 5 — Semantic retrieval and answer generation



Core RAG: Retrieval and generation

&#x20;Estimated: 4–5 days



Objective: Implement the actual question-answering pipeline.

This phase should receive particular attention. Avoid hiding the central RAG logic behind LangChain retrieval abstractions.

## 5.1 Implement question embedding

Reuse:

```
rag-service/app/services/embeddings.py
```

Add functionality to embed user questions.

Important:

- Use the same model as document embeddings.
- Use the same embedding dimensions.
- Apply consistent preprocessing and normalization.

## 5.2 Implement vector retrieval

Create:

```
rag-service/app/services/
└── retrieval.py

rag-service/app/db/
└── retrieval_repository.py
```

Implement your own cosine similarity SQL.

Tasks:

1. Accept the question embedding.
2. Query `document_chunks`.
3. Join `documents`.
4. Filter by authenticated user ID.
5. Filter to `READY` documents.
6. Apply optional selected-document filters.
7. Calculate cosine distance.
8. Order by distance ascending.
9. Retrieve the top five results.
10. Return document and page metadata.

Verify that the SQL actually returns the closest chunks.

Do not use an automatic retriever supplied by a framework.

## 5.3 Implement insufficient-evidence refusal

Create the configurable setting:

```
RAG_MIN_SIMILARITY
```

Tasks:

- Handle empty retrieval results.
- Calculate the highest similarity score.
- Compare it to your configured threshold.
- Return an insufficient-evidence result when appropriate.

Keep the threshold configurable.

Do not treat it as a mathematically calibrated confidence score.

## 5.4 Implement context construction

Create:

```
rag-service/app/services/
└── context_builder.py
```

Tasks:

- Receive the retrieved chunks.
- Assign deterministic source IDs.
- Construct document/page metadata.
- Format chunks into readable context.
- Build a mapping between source IDs and database metadata.

Example:

```
[S1]
Document: OS.pdf
Page: 42

Chunk content...


[S2]
Document: OS.pdf
Page: 43

Chunk content...
```

## 5.5 Integrate the hosted LLM

Create:

```
rag-service/app/services/
└── generation.py
```

Tasks:

- Configure the hosted LLM API.
- Read API key and model from environment variables.
- Construct the system prompt.
- Send retrieved context and question.
- Stream generated tokens.
- Handle provider errors.
- Enforce context-grounding instructions.

Implement only the generation functionality you actually need.

Do not build a generic LLM framework.

## 5.6 Implement citation mapping

Add:

```
rag-service/app/services/
└── citations.py
```

Tasks:

1. Assign IDs such as `[S1]`, `[S2]`.
2. Pass them in the LLM context.
3. Parse source markers from generated text.
4. Validate IDs against the retrieved source map.
5. Return the associated document ID, filename and page number.

The model should never be allowed to create arbitrary document IDs or page numbers.

## 5.7 Build the complete RAG orchestration

Create:

```
rag-service/app/services/
└── rag_pipeline.py
```

This should coordinate the existing functions:

```
User question
     |
     v
Question embedding
     |
     v
Vector similarity search
     |
     v
Top 5 chunks
     |
     v
Insufficient evidence check
     |
     +---- Insufficient ---> Refusal
     |
     v
Context construction
     |
     v
Prompt construction
     |
     v
Hosted LLM
     |
     v
Answer + citation references
```

Avoid putting all logic into one FastAPI route handler.

## 5.8 Create the internal QA endpoint

Create:

```
rag-service/app/api/
└── qa.py
```

Implement the internal question-answering endpoint:

```
POST /internal/qa/stream
```

For now, you can test it directly using an API client or a small Python test client. The complete Spring Boot streaming integration comes in Phase 6.

The request should carry:

- Authenticated user ID.
- Question.
- Optional document IDs.

FastAPI must verify its internal service key and apply the user ID to the retrieval query.

### Phase 5 completion checklist

- Question embedding works.
- Cosine similarity SQL is implemented manually.
- Top-five retrieval works.
- Retrieval respects document ownership.
- Selected-document filtering works.
- Only READY documents are searched.
- Similarity threshold works.
- Insufficient-evidence refusal works.
- Context includes document and page metadata.
- Hosted LLM responds correctly.
- Source IDs are deterministic.
- Citation mapping works.
- FastAPI can complete the complete RAG pipeline.

Deliverable: A working RAG backend that retrieves relevant PDF content and generates grounded answers with source metadata.

# Phase 6 — SSE gateway and complete frontend



Full application integration

&#x20;Estimated: 4–5 days



Objective: Connect the complete RAG system to React through Spring Boot and finish the user-facing application.

## 6.1 Implement Redis rate limiting

Create:

```
backend/spring-boot/src/main/java/com/askmydocs/
└── ratelimit/
    ├── RateLimitService.java
    └── RateLimitInterceptor.java
```

Use Redis with a simple atomic fixed-window counter.

Tasks:

- Identify users by authenticated user ID.
- Apply limits to expensive operations such as uploads and question generation.
- Set expiration for rate-limit keys.
- Return HTTP 429 when limits are exceeded.
- Return HTTP 503 for rate-limited operations when Redis is unavailable.

Do not use Redis for document storage, caching or job queues.

## 6.2 Implement the Spring Boot QA gateway

Create:

```
backend/spring-boot/src/main/java/com/askmydocs/qa/
├── QaController.java
├── QaService.java
├── QaRequest.java
└── SseEventHandler.java
```

Tasks:

1. Implement public question endpoint.
2. Validate JWT.
3. Obtain authenticated user ID.
4. Validate selected document ownership.
5. Apply Redis rate limiting.
6. Make internal HTTP request to FastAPI.
7. Consume the FastAPI SSE stream.
8. Forward incoming events to the browser.
9. Handle upstream errors.
10. Handle browser disconnects and close the upstream stream.

Use Spring MVC `SseEmitter` and `WebClient`.

Public endpoint:

```
POST /api/qa/stream
```

## 6.3 Finalize the SSE event protocol

Use these events consistently:

| Event     | Purpose                            |
| --------- | ---------------------------------- |
| `sources` | Send available citation metadata   |
| `token`   | Send generated answer text         |
| `refusal` | Send insufficient-evidence message |
| `error`   | Send controlled error information  |
| `done`    | Indicate completion                |

Example:

```
event: sources
data: {"sources":[...]}

event: token
data: {"text":"A process"}

event: token
data: {"text":" has its own address space."}

event: done
data: {"status":"completed"}
```

Send source metadata before the answer starts streaming.

React can then associate source markers in the answer with known citation metadata.

For generated markers, render only IDs that exist in the source mapping. An unrecognized source marker must not turn into a document link.

## 6.4 Implement React chat interface

Create:

```
frontend/src/features/chat/
├── ChatPage.jsx
├── ChatWindow.jsx
├── ChatInput.jsx
├── MessageList.jsx
├── MessageItem.jsx
├── StreamingMessage.jsx
├── Citation.jsx
├── DocumentSelector.jsx
├── useChat.js
└── sseParser.js
```

Implement:

Chat interface

- Question input.
- Submit question.
- Display previous messages during the current session.
- Display user questions.
- Display generated answers.
- Loading and streaming indicators.

Document selection

- Show READY documents.
- Allow the user to select specific documents.
- Allow searching across all READY documents.

SSE handling

- Send POST request using `fetch()`.
- Include Authorization header.
- Parse incoming SSE events from `ReadableStream`.
- Handle events split across network chunks.
- Append token content incrementally.
- Handle refusal and error events.
- Stop loading on `done`.

Keep the chat session in frontend state. Persistent chat history is not part of this project's scope.

## 6.5 Implement clickable citations

Create:

```
frontend/src/features/chat/
└── Citation.jsx
```

The process should be:

```
Answer contains [S1]
       |
       v
React resolves S1
       |
       v
Get document ID and page number
       |
       v
Fetch authorized PDF through Spring Boot
       |
       v
Create browser object URL
       |
       v
Open PDF at #page=42
```

Because the PDF endpoint requires JWT authentication, fetch the PDF with the Authorization header first, then create an object URL. A normal browser hyperlink cannot attach your bearer header automatically.

Example displayed citation:

Operating_Systems.pdf

Page 42

Clicking the reference should open the correct page in the browser's PDF viewer.

## 6.6 Complete the frontend layout

Create or complete:

```
frontend/src/pages/
├── LoginPage.jsx
├── RegisterPage.jsx
├── DocumentsPage.jsx
└── ChatPage.jsx
```

The main interface needs:

- Navigation.
- Document management.
- Document upload.
- Chat interface.
- Selected documents.
- Processing status.
- Citations.
- Logout.

Do not spend excessive time on visual polish.

Prioritize a clean, responsive interface and correct behavior.

### Phase 6 completion checklist

- Redis rate limiting works.
- Spring Boot validates QA requests.
- Spring Boot forwards requests to FastAPI.
- FastAPI streams events.
- Spring Boot forwards SSE events.
- React consumes SSE successfully.
- Answer tokens appear incrementally.
- Refusal events work.
- Error events work.
- Citations are displayed correctly.
- Citation links open authorized PDFs at the right page.
- Document selection works.
- All-document search works.
- User-specific isolation still works.
- Complete application works from login to cited answer.

Major milestone

At the end of Phase 6, AskMyDocs must be demonstrable end to end.

# Phase 7 — Testing, evaluation and reliability



Quality assurance

&#x20;Estimated: 3–4 days



Objective: Verify the correctness of the complete application instead of relying on successful manual demonstrations.

## 7.1 Spring Boot unit tests

Create tests inside:

```
backend/spring-boot/src/test/
└── java/com/askmydocs/
    ├── auth/
    ├── documents/
    ├── qa/
    └── ratelimit/
```

Test:

- Registration.
- BCrypt password verification.
- JWT generation and validation.
- Authorization.
- Document ownership.
- File validation.
- Document deletion.
- Rate limiting.
- Error handling.

Use JUnit and Mockito.

## 7.2 FastAPI unit tests

Create:

```
rag-service/tests/
├── test_extraction.py
├── test_chunking.py
├── test_embeddings.py
├── test_ingestion.py
├── test_retrieval.py
├── test_generation.py
├── test_citations.py
└── test_rag_pipeline.py
```

Test:

- PDF extraction.
- Original page preservation.
- Chunk size and overlap.
- Embedding dimensions.
- Vector retrieval logic.
- Similarity threshold.
- Context construction.
- Citation parsing.
- LLM failure handling.

Mock hosted LLM calls in unit tests.

## 7.3 Database integration tests

Use Testcontainers with PostgreSQL configured with pgvector.

Verify:

- Database migration execution.
- Vector insertion.
- Cosine similarity search.
- Retrieval ordering.
- Ownership filtering.
- Document deletion and cascades.
- Ingestion transaction rollback.

Use an actual pgvector-enabled database rather than substituting an in-memory mock for vector behavior.

## 7.4 API integration tests

Verify the complete APIs:

| Feature               | Expected behavior      |
| --------------------- | ---------------------- |
| Registration          | New user created       |
| Login                 | Valid JWT issued       |
| Invalid login         | 401                    |
| Unauthorized endpoint | 401                    |
| Valid upload          | 202                    |
| Invalid PDF           | Rejected               |
| Document listing      | Own documents only     |
| Document deletion     | Owned document removed |
| Question endpoint     | SSE response           |
| Unsupported question  | Refusal event          |
| Redis limit exceeded  | 429                    |

## 7.5 User-isolation tests

Create two test accounts.

```
User A
  └── OS.pdf

User B
  └── DBMS.pdf
```

Test these cases:

- User B cannot list OS.pdf.
- User B cannot view OS.pdf's status.
- User B cannot download OS.pdf.
- User B cannot delete OS.pdf.
- User B cannot select OS.pdf for retrieval.
- User B's QA request never retrieves OS.pdf chunks.
- User B never receives citations referencing OS.pdf.

These are mandatory security tests, not optional improvements.

## 7.6 RAG evaluation dataset

Create:

```
evaluation/
├── questions.json
└── evaluate.py
```

Prepare approximately 40 questions from your test PDFs.

Suggested dataset:

| Type                     | Questions |
| ------------------------ | --------- |
| Direct factual questions | 15        |
| Multi-chunk questions    | 10        |
| Cross-section questions  | 5         |
| Unanswerable questions   | 10        |
| Total                    | 40        |

Store:

- Question.
- Expected answer.
- Expected document.
- Expected page numbers.
- Expected supporting chunks.
- Whether the question is answerable.

Implement Recall\@5.

Also manually evaluate:

- Answer correctness.
- Grounding.
- Citation correctness.
- Refusal correctness.
- Completeness.

Save the results in a simple CSV or Markdown report.

## 7.7 Error and reliability testing

Verify practical failure scenarios:

- FastAPI unavailable during upload.
- Invalid PDF.
- Empty PDF.
- Oversized upload.
- Embedding model initialization failure.
- Embedding inference failure.
- LLM API timeout.
- LLM streaming interruption.
- Database unavailable.
- Redis unavailable.
- Deleted document during ingestion.
- Browser disconnect during SSE.

Make sure errors are handled without exposing secrets or leaving partial database state.

### Phase 7 completion checklist

- Spring Boot unit tests pass.
- FastAPI unit tests pass.
- Database integration tests pass.
- API tests pass.
- User-isolation tests pass.
- Citation tests pass.
- RAG evaluation dataset is complete.
- Recall\@5 is measured.
- Answer quality has been manually evaluated.
- Error scenarios have been tested.
- No critical correctness or security bugs remain.

Deliverable: A tested system with measurable retrieval quality and verified user isolation.

# Phase 8 — Cleanup, documentation and finalization



Final phase

&#x20;Estimated: 2 days



Objective: Turn the working application into a clean, reproducible, interview-ready GitHub project.

## 8.1 Code cleanup

Review all three application components.

Spring Boot

- Remove unused classes and methods.
- Remove redundant DTOs.
- Remove unnecessary dependencies.
- Check exception handling.
- Check ownership verification.
- Remove duplicated business logic.

FastAPI

- Remove unused functions.
- Ensure the RAG pipeline has clear responsibilities.
- Check SQL queries.
- Remove unnecessary abstractions.
- Check embedding and model initialization.
- Remove unused packages.

React

- Remove unused components.
- Remove dead code.
- Avoid duplicated API calls.
- Verify state management.
- Check loading and error handling.
- Check responsiveness.

Do not rewrite working features simply for stylistic preferences.

## 8.2 Finalize project documentation

Complete:

```
README.md

docs/
├── architecture.md
├── api-design.md
├── database-design.md
└── evaluation.md
```

### README should include

1. Project introduction.
2. Problem statement.
3. Features.
4. Screenshots.
5. Technology stack.
6. Architecture.
7. RAG pipeline.
8. Database schema.
9. API documentation.
10. Project structure.
11. Environment variables.
12. Local setup instructions.
13. Docker Compose instructions.
14. Testing instructions.
15. Evaluation results.
16. Design decisions.
17. Limitations.
18. Future improvements.

## 8.3 Architecture diagrams

Create a small set of diagrams for the repository:

| Diagram             | What it communicates             |
| ------------------- | -------------------------------- |
| System architecture | All components and communication |
| Database ER diagram | Users, documents and chunks      |
| Ingestion flow      | PDF to embeddings                |
| Retrieval flow      | Question to answer               |
| Authentication flow | Registration, login and JWT      |
| SSE flow            | FastAPI to Spring Boot to React  |

Use Mermaid in your `docs/architecture.md` rather than maintaining unnecessary diagram files and source formats.

## 8.4 Verify a clean installation

This is particularly important.

Pretend you are a new developer cloning the repository.

Verify:

1. Clone the repository.
2. Configure `.env`.
3. Run Docker Compose.
4. Verify database migrations.
5. Register a user.
6. Upload a sample PDF.
7. Wait for processing.
8. Ask a question.
9. Receive an answer.
10. Click the citation.
11. Open the correct PDF page.
12. Test an unsupported question.
13. Log in as another user and verify isolation.

If this complete flow works on a clean setup, the project is ready for demonstration.

### Phase 8 completion checklist

- Unused code removed.
- Dependencies reviewed.
- Error handling reviewed.
- README finalized.
- Architecture diagrams added.
- Database diagram added.
- Evaluation report included.
- Environment setup documented.
- Docker Compose verified.
- No credentials committed.
- GitHub repository is clean.
- Complete end-to-end demonstration works.

Deliverable: A complete, documented and reproducible AskMyDocs repository.

# 2. Complete project file structure

Here is the consolidated target structure you should gradually build by following the phases.

Do not create every file on day one. Create each file when its corresponding phase starts.

```

askmydocs/
│
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   │   ├── http.js
│   │   │   ├── authApi.js
│   │   │   └── documentApi.js
│   │   │
│   │   ├── components/
│   │   ├── features/
│   │   │   ├── auth/
│   │   │   │   ├── AuthContext.jsx
│   │   │   │   └── ProtectedRoute.jsx
│   │   │   │
│   │   │   ├── documents/
│   │   │   │   ├── DocumentList.jsx
│   │   │   │   ├── DocumentCard.jsx
│   │   │   │   ├── DocumentUpload.jsx
│   │   │   │   ├── DocumentStatus.jsx
│   │   │   │   └── useDocuments.js
│   │   │   │
│   │   │   └── chat/
│   │   │       ├── ChatPage.jsx
│   │   │       ├── ChatWindow.jsx
│   │   │       ├── ChatInput.jsx
│   │   │       ├── MessageList.jsx
│   │   │       ├── MessageItem.jsx
│   │   │       ├── StreamingMessage.jsx
│   │   │       ├── Citation.jsx
│   │   │       ├── DocumentSelector.jsx
│   │   │       ├── useChat.js
│   │   │       └── sseParser.js
│   │   │
│   │   ├── hooks/
│   │   ├── pages/
│   │   │   ├── LoginPage.jsx
│   │   │   ├── RegisterPage.jsx
│   │   │   └── DocumentsPage.jsx
│   │   │
│   │   ├── utils/
│   │   ├── App.jsx
│   │   └── main.jsx
│   │
│   ├── Dockerfile
│   └── package.json
│
├── backend/
│   └── spring-boot/
│       ├── src/
│       │   ├── main/
│       │   │   ├── java/com/askmydocs/
│       │   │   │   ├── auth/
│       │   │   │   ├── config/
│       │   │   │   ├── documents/
│       │   │   │   ├── qa/
│       │   │   │   ├── ragclient/
│       │   │   │   ├── ratelimit/
│       │   │   │   └── common/
│       │   │   │
│       │   │   └── resources/
│       │   │       └── db/migration/
│       │   │           ├── V1__create_users.sql
│       │   │           ├── V2__create_documents.sql
│       │   │           └── V3__create_document_chunks.sql
│       │   │
│       │   └── test/java/com/askmydocs/
│       │
│       ├── Dockerfile
│       └── pom.xml
│
├── rag-service/
│   ├── app/
│   │   ├── api/
│   │   │   ├── internal.py
│   │   │   └── qa.py
│   │   │
│   │   ├── services/
│   │   │   ├── extraction.py
│   │   │   ├── chunking.py
│   │   │   ├── embeddings.py
│   │   │   ├── ingestion.py
│   │   │   ├── retrieval.py
│   │   │   ├── retrieval_repository.py
│   │   │   ├── context_builder.py
│   │   │   ├── generation.py
│   │   │   ├── citations.py
│   │   │   └── rag_pipeline.py
│   │   │
│   │   ├── db/
│   │   │   ├── connection.py
│   │   │   ├── queries.py
│   │   │   └── chunk_repository.py
│   │   │
│   │   ├── schemas/
│   │   │   ├── document.py
│   │   │   └── qa.py
│   │   │
│   │   ├── config.py
│   │   └── main.py
│   │
│   ├── tests/
│   ├── Dockerfile
│   └── requirements.txt
│
├── infrastructure/
│   └── docker-compose.yml
│
├── docs/
│   ├── architecture.md
│   ├── api-design.md
│   ├── database-design.md
│   └── evaluation.md
│
├── evaluation/
│   ├── questions.json
│   └── evaluate.py
│
├── .env.example
├── .gitignore
└── README.md

```

The exact number of files can change slightly as implementation evolves. The important thing is to retain the responsibilities and boundaries, not to create empty files just to match a directory tree.

# 3. Feature completion matrix

Use this to ensure that no required feature gets forgotten.

| Required feature              | Phase | Implemented in         |
| ----------------------------- | ----- | ---------------------- |
| User registration             | 2     | Spring Boot + React    |
| User login                    | 2     | Spring Boot + React    |
| BCrypt hashing                | 2     | Spring Boot            |
| JWT authentication            | 2     | Spring Boot            |
| PDF upload                    | 3     | Spring Boot + React    |
| PDF storage                   | 3     | Spring Boot            |
| Document listing              | 3     | Spring Boot + React    |
| Processing status             | 3–4   | Both backends + React  |
| Document deletion             | 3     | Spring Boot            |
| User-specific access          | 2–3   | Spring Boot            |
| PDF extraction                | 4     | FastAPI                |
| Page preservation             | 4     | FastAPI                |
| Chunking and overlap          | 4     | FastAPI                |
| Embedding generation          | 4     | FastAPI                |
| Vector storage                | 4     | FastAPI + pgvector     |
| Question embedding            | 5     | FastAPI                |
| Cosine similarity SQL         | 5     | FastAPI                |
| Top-5 retrieval               | 5     | FastAPI                |
| Insufficient-evidence refusal | 5     | FastAPI                |
| Context construction          | 5     | FastAPI                |
| Hosted LLM generation         | 5     | FastAPI                |
| Citation mapping              | 5     | FastAPI                |
| SSE streaming                 | 6     | All three applications |
| Clickable citations           | 6     | React + Spring Boot    |
| Redis rate limiting           | 6     | Spring Boot            |
| Unit and integration testing  | 7     | Both backends          |
| User-isolation testing        | 7     | Both backends          |
| Recall\@5 evaluation          | 7     | FastAPI/evaluation     |
| Documentation                 | 8     | Repository             |

# 4. Critical development rules

These are the rules I would follow throughout development to keep the project manageable.

Rule 1 — Complete one phase before starting the next.

Do not start building the chat interface while document ingestion is incomplete. The phases have dependencies.

Rule 2 — Test each backend independently before integration.

For example, test FastAPI's retrieval pipeline independently before connecting it to Spring Boot.

Rule 3 — Keep the RAG logic visible.

You should personally understand and implement:

- Text extraction.
- Chunk creation.
- Embedding generation.
- Vector storage.
- Cosine similarity SQL.
- Retrieval.
- Context creation.
- Prompt construction.
- Citation mapping.

These are the most important parts of your project.

Rule 4 — Do not expand the scope mid-project.

Do not suddenly add:

- Chat history persistence.
- Agents.
- Hybrid search.
- Reranking.
- OCR.
- Multiple embedding models.
- HNSW tuning before exact search works.
- Advanced frontend animation.

Finish the agreed scope first.

Rule 5 — Make every phase demonstrable.

At the end of a phase, you should have something working that you can show, test or explain.

Rule 6 — Use AI coding agents as implementation assistants, not project owners.

You can use an agent to implement a specific module, review code or generate tests. But give it phase-specific tasks and review its changes. Do not hand over the entire repository and ask it to build AskMyDocs in one shot.

# 5. Final project acceptance checklist

This is the final definition of done. Once everything here works, the project is complete.

Project completion

# 0/39

0% of final acceptance criteria checked

Authentication

User can register and log in.

Passwords are BCrypt-hashed.

JWT-protected APIs work.

Logout works.

Document management

User can upload PDF files.

User can view uploaded documents.

Processing status is displayed.

User can delete documents.

User can open authorized original PDFs.

Document ingestion

PDF text extraction works.

Original page numbers are retained.

Chunks use 800-character initial size and 120-character overlap.

Embeddings contain 384 dimensions.

Chunks and embeddings are stored in pgvector.

Failed ingestion does not leave partial chunks.

RAG pipeline

Question embedding works.

Top-5 cosine similarity SQL works.

Retrieval is restricted to the authenticated user's documents.

Selected-document filtering works.

Similarity threshold and refusal work.

Hosted LLM generates grounded answers.

Citation markers map to actual retrieved sources.

Frontend and streaming

React chat works.

Answers stream through Spring Boot SSE.

Refusals and errors display correctly.

Citations are clickable.

PDF opens at the correct page.

Security and reliability

User A cannot access User B's documents.

Redis rate limiting works.

Invalid PDFs and oversized files are handled.

LLM and embedding failures are handled.

Deleted documents cannot be retrieved.

Testing and delivery

Unit and integration tests pass.

User-isolation tests pass.

Citation tests pass.

30–50 question evaluation dataset exists.

Recall\@5 is measured.

README and diagrams are complete.

Docker Compose clean startup works.

Reset checklist

## My recommendation for how we should execute this roadmap

Follow the phases in exactly this order.

I recommend breaking individual phases into smaller implementation milestones, rather than asking an AI agent to complete an entire phase without review.

For each phase, use this cycle:

1. Understand the architecture and expected output.
2. Prepare a detailed implementation plan for that phase.
3. Implement its tasks.
4. Review the code and understand the important decisions.
5. Run tests and verify the acceptance criteria.
6. Clean up the implementation before moving forward.

The first implementation target should be Phase 1 only. Once the infrastructure and repository are working, move to Phase 2.

The key milestone is Week 4: a user should be able to upload a PDF, ask a question, receive a streamed answer and click a citation that opens the correct original page. Everything in Week 5 should strengthen and validate that working application, not rescue an unfinished one.