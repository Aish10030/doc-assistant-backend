# Document Assistant

Chat with your PDFs. Upload a document, ask questions, and get answers grounded
in its content, with source citations. Built with Spring Boot, Spring AI, Angular
and the Gemini API.

**Frontend repository:** https://github.com/Aish10030/doc-assistant-frontend

![Chat with sources](docs/screenshots/chat-sources.png)

## Features

- Retrieval-Augmented Generation (RAG) over uploaded PDFs
- Source citations (file name and page) shown with each answer
- Streaming responses using Server-Sent Events
- Per-conversation chat memory
- Multiple conversations per user: create, rename, delete
- PDFs are scoped to a conversation and can be removed
- Register / log in with token-based authentication; every user sees only their own data
- Dark and light theme, markdown rendering

## Tech stack

| Layer | Technology |

| Backend | Java 21, Spring Boot 4, Spring AI 2, Spring Security, Spring Data JPA |
| AI | Google Gemini (chat model and embeddings) |
| Database | MySQL |
| Vector store | Spring AI SimpleVectorStore (persisted to a JSON file) |
| Frontend | Angular |

## Architecture

```mermaid
flowchart LR
  A[Angular] -->|HTTP and SSE| B[Spring Boot API]
  B --> C[(MySQL: users, chats, messages, documents)]
  B --> D[Vector store: PDF chunks]
  B --> E[Gemini API: chat and embeddings]
```

## How the RAG flow works

1. **Upload:** the PDF is read page by page, split into chunks, and each chunk is
   converted to an embedding. The chunks are stored in the vector store with the
   conversation ID in their metadata.
2. **Ask:** the question is embedded, the most similar chunks from the same
   conversation are retrieved, and they are added to the system prompt as context.
3. **Answer:** Gemini answers from that context. The reply is streamed to the
   browser, and the source pages are sent as the last event.

## Run locally

### Prerequisites

- Java 21
- MySQL running locally
- A Gemini API key from Google AI Studio

### Configuration

Set these environment variables before starting the backend:

| Variable | Required | Description |

| `GEMINI_API_KEY` | Yes | Gemini API key |

| `DB_PASSWORD` | Yes | MySQL password |

| `DB_USERNAME` | No | Defaults to `root` |

| `DB_URL` | No | Defaults to local MySQL, database `doc_assistant` |

| `CORS_ALLOWED_ORIGIN` | No | Defaults to `http://localhost:4200` |

The database is created automatically on first start.

### Start the backend (PowerShell)

```powershell
$env:GEMINI_API_KEY="your-key"
$env:DB_PASSWORD="your-mysql-password"
.\mvnw spring-boot:run
```

The API runs on http://localhost:8080. Then start the frontend, see the
[frontend repository](https://github.com/Aish10030/doc-assistant-frontend).

## API overview

| Method | Endpoint | Description |

| POST | `/api/auth/register`, `/api/auth/login` | Create an account / log in |

| POST | `/api/auth/logout` | Invalidate the token |

| GET, POST | `/api/conversations` | List / create conversations |

| PATCH, DELETE | `/api/conversations/{id}` | Rename / delete a conversation |

| GET | `/api/conversations/{id}/messages` | Messages of a conversation |

| GET | `/api/ai/chat/stream` | Streaming answer (SSE) with sources |

| POST, GET | `/api/docs/upload`, `/api/docs` | Upload / list PDFs of a conversation |

| DELETE | `/api/docs/{id}` | Remove a PDF and its chunks |

## Security notes

- Passwords are stored as BCrypt hashes
- Login tokens are random, and only their SHA-256 hash is stored in the database
- Every conversation and document endpoint checks that the resource belongs to the
  logged-in user
- API keys and passwords are read from environment variables, never committed

## Known limitations

- Text-based PDFs only (scanned PDFs would need OCR)
- Embeddings are kept in a local JSON file, so they do not survive on hosts with
  ephemeral storage
- Gemini free-tier quota limits the number of requests per day

## Screenshots

**| Login | Dark theme |**

![Login](docs/screenshots/login.png) 

![Dark theme](docs/screenshots/dark-theme.png)

**Rename / delete**

![Rename and delete](docs/screenshots/rename-delete.png)