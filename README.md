# ChatApp — Real-Time Messaging Platform

A full-stack real-time messaging web application featuring JWT-authenticated WebSockets (STOMP/SockJS), friend management, media & document sharing with signed URLs, read receipts, typing indicators, and MySQL persistence. Built with **React 18 (Vite)**, **Spring Boot 3.3.4**, and **MySQL 8**.

![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.4-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white)

<div align="center">
  <br/>
  <img src="Screenshots/chat-area.png" alt="ChatApp Real-Time Messaging Interface" width="850"/>
  <br/>
  <em>ChatApp Workspace — Contact List, Real-Time Messaging, Read Receipts &amp; Date Capsules</em>
</div>

<details>
<summary><strong>More screenshots — Landing Page, Auth, Welcome Screen &amp; Modals</strong></summary>
<br/>
<div align="center">
  <img src="Screenshots/home-page.png" alt="ChatApp Home Page" width="850"/>
  <br/>
  <em>Landing Page — Hero Section &amp; Live Chat Preview</em>
  <br/><br/>
  <img src="Screenshots/features.png" alt="ChatApp Features Section" width="420"/>
  <img src="Screenshots/footer.png" alt="ChatApp Features and Footer" width="420"/>
  <br/>
  <em>Features Overview &amp; Footer</em>
  <br/><br/>
  <img src="Screenshots/login-page.png" alt="Login Page" width="420"/>
  <img src="Screenshots/register-page.png" alt="Register Page" width="420"/>
  <br/>
  <em>Login &amp; Registration</em>
  <br/><br/>
  <img src="Screenshots/chat-home.png" alt="Chat Welcome Screen" width="850"/>
  <br/>
  <em>Welcome Screen — Default View Before Selecting a Contact</em>
  <br/><br/>
  <img src="Screenshots/add-friend-modal.png" alt="Add Friend Modal" width="420"/>
  <img src="Screenshots/settings-modal.png" alt="Settings Modal" width="420"/>
  <br/>
  <em>Add Friend &amp; Account Settings Modals</em>
</div>
</details>

---

## Live Demo

- **Frontend (Vercel):** [https://real-time-chat-app-eta-roan.vercel.app/](https://real-time-chat-app-eta-roan.vercel.app/)
- **Backend API (Render):** [https://real-time-chat-app-hxla.onrender.com](https://real-time-chat-app-hxla.onrender.com)

> [!NOTE]
> The backend is hosted on Render's free tier and spins down after inactivity (first request may take 30–60s). To test live messaging quickly, open a second incognito window, register two accounts, accept a friend request, and start chatting.

---

## Table of Contents

- [Engineering Highlights](#engineering-highlights)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture & Structure](#architecture--structure)
- [Getting Started](#getting-started)
- [API & WebSocket Reference](#api--websocket-reference)
- [Contributing](#contributing)
- [Author](#author)

---

## Engineering Highlights

- **Authenticated WebSockets:** `JwtChannelInterceptor` validates the `Bearer` JWT on STOMP `CONNECT` and binds the authenticated `Principal` to the session, while `AccessService` verifies accepted friendship and conversation ownership on every message, typing event, and read receipt.
- **Hardened File Pipeline:** `FileService` validates allowed extensions, inspects file magic bytes (JPEG, PNG, GIF, PDF, DOCX, PPTX), enforces per-user storage quotas (`500MB` default), and serves downloads via short-lived signed file JWTs (`GET /files/{filename}?token=...`) with `X-Content-Type-Options: nosniff`.
- **Observability & Error Handling:** `RequestIdFilter` attaches `X-Request-Id` to logs and responses, `GlobalExceptionHandler` returns structured `ApiErrorResponse` payloads with Jakarta Bean Validation, and Spring Boot Actuator exposes `/actuator/health`.
- **Frontend Security & Accessibility:** Self-hosted `@fontsource/inter` and `@fortawesome/fontawesome-free` (no external font/icon CDNs), CSP & security headers in `vercel.json`, URL protocol/origin validation in `fileHelpers.js`, and focus-trapped modals (`useModalFocus`).

---

## Features

- **Real-Time Chat:** Instant private messaging over STOMP/SockJS WebSockets with live online/last-seen presence, animated typing indicators, and `SENT` → `READ` read receipts.
- **Friend Management:** Send, accept, decline, and remove contacts; unread counts, toast alerts, and notification audio keep conversations up to date.
- **Media & Document Sharing:** Upload and preview images, videos, audio (custom audio player), and documents up to 70MB client-side (100MB server limit).
- **Responsive UI & Controls:** Resizable desktop sidebar, mobile slide-over view, contact search, message deletion, clear chat, and profile/password updates.

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React 18, React Router v6, Vite 5, CSS Modules, Axios, `@stomp/stompjs`, `sockjs-client`, self-hosted `@fontsource/inter` & Font Awesome |
| **Backend** | Java 17, Spring Boot 3.3.4, Spring Security, Spring WebSocket (STOMP), Spring Data JPA, Jakarta Validation, JJWT, Spring Boot Actuator, Lombok |
| **Database & Infra** | MySQL 8, Docker, Vercel |

---

## Architecture & Structure

```mermaid
graph TD
    Client[Client Browser - React App]
    Backend[Backend Server - Spring Boot]
    DB[(MySQL Database)]

    Client -->|HTTP/REST| Backend
    Client -->|WebSocket| Backend
    Backend --> DB
```

<details>
<summary><strong>View full project &amp; codebase structure</strong></summary>

```text
ChatApp/
├── Backend/
│   ├── Dockerfile                            # Multi-stage Maven + Temurin 17 JRE image
│   ├── pom.xml                               # Spring Boot 3.3.4, Security, WebSocket, JJWT, Actuator
│   ├── .env.example                          # Backend environment variable template
│   └── src/
│       ├── main/java/com/chatapp/
│       │   ├── config/                       # SecurityConfig, WebSocketConfig, GlobalExceptionHandler, RequestIdFilter
│       │   ├── controller/                   # UserController, ChatController, FileController
│       │   ├── dto/                          # Validated request/response DTOs & ApiErrorResponse
│       │   ├── entity/                       # User, Contact, Message & status/type enums
│       │   ├── exception/                    # FileStorageException, ForbiddenException
│       │   ├── repository/                   # UserRepository, ContactRepository, MessageRepository
│       │   ├── security/                     # JwtUtil, JwtAuthFilter, JwtChannelInterceptor
│       │   ├── service/                      # UserService, ChatService, FileService, AccessService
│       │   └── ChatApplication.java
│       ├── main/resources/
│       │   └── application.properties        # Env-driven datasource, CORS & upload config
│       └── test/java/com/chatapp/            # Context, JWT, ChannelInterceptor, Access & File tests
├── Frontend/
│   ├── vercel.json                           # SPA rewrites + CSP & security headers
│   ├── package.json                          # React 18, Vite, STOMP.js, self-hosted assets
│   ├── vite.config.js                        # Dev server (port 3000) & API/WS proxy
│   └── src/
│       ├── components/
│       │   ├── auth/                         # Login, Register
│       │   ├── chat/                         # ChatApp, ChatArea, ChatHeader, MessageBubble, MessageInput, CustomAudioPlayer
│       │   ├── common/                       # PrivateRoute, Toast
│       │   ├── landing/                      # LandingPage, Navbar, Hero, Features, Footer
│       │   ├── modals/                       # AddFriend, Requests, Settings, Confirm, Logout, MediaModal
│       │   └── sidebar/                      # Sidebar, SearchBar, UserItem
│       ├── context/                          # AuthContext, WebSocketContext
│       ├── hooks/                            # useModalFocus (focus trap, Escape, scroll lock)
│       ├── services/                         # api, authService, chatService, friendService, fileService
│       └── utils/                            # dateFormatter, errorMessage, errorHandler, fileHelpers
├── Screenshots/                              # App UI screenshots
└── README.md
```

</details>

---

## Getting Started

### Prerequisites
- Java 17+
- MySQL 8.0+
- Node.js 18+ and npm

### 1. Clone & Database Setup

```bash
git clone https://github.com/TrinadhGorrela/real-time-chat-app.git
cd real-time-chat-app
```

```sql
CREATE DATABASE chatapp;
```

### 2. Backend Setup

```powershell
# Windows (PowerShell)
Copy-Item Backend\.env.example Backend\.env
# Update Backend\.env with your MySQL credentials & Base64 JWT_SECRET, then run:
cd Backend
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
cp Backend/.env.example Backend/.env
cd Backend
./mvnw spring-boot:run
```

Backend runs on `http://localhost:8081`.

### 3. Frontend Setup

```bash
cd Frontend
cp .env.example .env
npm install
npm run dev
```

Frontend runs on `http://localhost:3000`.

### Environment Variables, Docker & Tests

<details>
<summary><strong>Environment variables (<code>Backend/.env</code> &amp; <code>Frontend/.env</code>)</strong></summary>

| File | Variable | Description | Default |
| --- | --- | --- | --- |
| `Backend/.env` | `PORT` | Backend server port | `8081` |
| `Backend/.env` | `SPRING_DATASOURCE_URL` | MySQL JDBC URL | required |
| `Backend/.env` | `SPRING_DATASOURCE_USERNAME` | Database username | required |
| `Backend/.env` | `SPRING_DATASOURCE_PASSWORD` | Database password | required |
| `Backend/.env` | `JWT_SECRET` | Base64-encoded signing key (`openssl rand -base64 64`) | required |
| `Backend/.env` | `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins | localhost + Vercel URL |
| `Backend/.env` | `APP_UPLOAD_DIR` | Upload directory path | `./uploads` |
| `Backend/.env` | `APP_MAX_USER_STORAGE_MB` | Per-user upload quota in MB | `500` |
| `Frontend/.env` | `VITE_API_URL` | Backend REST API URL | `http://localhost:8081` |
| `Frontend/.env` | `VITE_WS_URL` | Backend SockJS/STOMP URL | `http://localhost:8081/ws` |

</details>

<details>
<summary><strong>Docker run &amp; test commands</strong></summary>

```bash
# Run Backend with Docker
cd Backend
docker build -t chatapp-backend .
docker run -p 8081:8081 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/chatapp \
  -e SPRING_DATASOURCE_USERNAME=root \
  -e SPRING_DATASOURCE_PASSWORD=your_mysql_password \
  -e JWT_SECRET=your_base64_secret \
  chatapp-backend
```

```bash
# Backend tests (12 JUnit tests)
cd Backend && .\mvnw.cmd test   # or ./mvnw test

# Frontend lint & production build
cd Frontend && npm run lint && npm run build
```

</details>

---

## API & WebSocket Reference

### Sample `MessageResponse`

```json
{
  "id": 62,
  "sender": "trinadh@example.com",
  "receiver": "bunny@example.com",
  "content": "Hey, did you see the latest build?",
  "status": "READ",
  "timestamp": "2026-06-20T06:20:00",
  "messageType": "TEXT",
  "fileUrl": "",
  "fileName": "",
  "fileSize": 0
}
```

<details>
<summary><strong>View all REST endpoints &amp; WebSocket topics</strong></summary>

#### Auth & User Endpoints
| Method | Endpoint | Description | Auth Required |
| --- | --- | --- | --- |
| `POST` | `/chatapp/adduser` | Register new user | No |
| `POST` | `/chatapp/validateuser` | Login and receive JWT | No |
| `GET` | `/chatapp/status/check/{email}` | Get friend online status & last seen | Yes |
| `POST` | `/chatapp/update-name` | Update display name | Yes |
| `POST` | `/chatapp/update-password` | Update password | Yes |

#### Friend & Chat Endpoints
| Method | Endpoint | Description | Auth Required |
| --- | --- | --- | --- |
| `POST` | `/chatapp/request` | Send friend request | Yes |
| `GET` | `/chatapp/requests` | Get incoming pending requests | Yes |
| `POST` | `/chatapp/accept` | Accept friend request | Yes |
| `POST` | `/chatapp/decline` | Decline friend request | Yes |
| `GET` | `/chatapp/mycontacts` | Get accepted contacts + unread counts | Yes |
| `POST` | `/chatapp/delete-contact` | Remove a contact | Yes |
| `GET` | `/chatapp/messages/{user1}/{user2}` | Get chat history | Yes |
| `DELETE` | `/chatapp/message/{id}` | Delete a message (and attached file) | Yes |
| `POST` | `/chatapp/clear-chat` | Clear full conversation | Yes |

#### File & Health Endpoints
| Method | Endpoint | Description | Auth Required |
| --- | --- | --- | --- |
| `POST` | `/files/upload` | Upload media/document (returns signed URL) | Yes |
| `GET` | `/files/{filename}?token={jwt}` | Download/view file via short-lived file JWT | Signed Token |
| `GET` | `/actuator/health` | Application health status | No |

#### WebSocket (STOMP over `/ws` — `Authorization: Bearer <jwt>` on `CONNECT`)
| Direction | Destination / Topic | Payload | Description |
| --- | --- | --- | --- |
| Client → Server | `/app/chat` | `{ receiver, content, messageType, fileUrl, fileName, fileSize }` | Send text or file message |
| Client → Server | `/app/chat.typing` | `{ receiver, isTyping }` | Broadcast typing status |
| Client → Server | `/app/chat.readMessage` | `{ receiver, status }` | Mark messages as `READ` |
| Server → Client | `/topic/private/{email}` | `MessageResponse` or `{ type: "READ_RECEIPT", reader }` | Incoming messages & read receipts |
| Server → Client | `/topic/typing/{email}` | `{ sender, isTyping }` | Contact typing status |
| Server → Client | `/topic/status` | `{ email, isOnline, lastSeen }` | Online presence updates |

</details>

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/your-feature`)
3. Commit changes (`git commit -m "Add your feature"`)
4. Push to branch (`git push origin feature/your-feature`)
5. Open a Pull Request

---

## Author

**Siva Satya Trinadh Gorrela**

- **Email:** [trinadh.gorrela2004@gmail.com](mailto:trinadh.gorrela2004@gmail.com)
- **LinkedIn:** [Siva Satya Trinadh Gorrela](https://www.linkedin.com/in/trinadhgorrela/)
- **GitHub:** [TrinadhGorrela](https://github.com/TrinadhGorrela)
