# Support Demo Project

A comprehensive Telegram Support Bot system built with Spring Boot and Kotlin. This application facilitates communication between users seeking support and operators who can provide assistance in multiple languages.

## 🚀 Features

### 🤖 Telegram Bot Capabilities
- **Multi-Role Support:** Distinct interfaces for **Users**, **Operators**, and **Admins**.
- **Multi-Language Support:** Fully localized in **Uzbek (UZ)**, **Russian (RU)**, and **English (EN)**.
- **Session Management:** Automated matchmaking between users and available operators based on language proficiency.
- **Rich Messaging:** Supports Text, Photos, Documents, Voice messages, and Videos.
- **Message Editing:** Synchronized message editing between user and operator during an active session.
- **Rating System:** Users can rate operators and provide feedback after a session is closed.

### 👥 Roles & Workflows
- **User:**
  - Registration with phone number and name.
  - Requesting support and waiting in a queue.
  - Chatting with an assigned operator.
  - Viewing session history and rating operators.
- **Operator:**
  - Status management (Online, Offline, Break).
  - Language proficiency management.
  - Handling multiple user sessions (one at a time).
  - Viewing personal statistics and performance ratings.
- **Admin:**
  - Managing operators and users.
  - Monitoring active and waiting sessions.
  - Broadcasting messages to all users.
  - Force-closing sessions if necessary.

## 🤖 How to use the Telegram Bot

### 1. Registration
Upon sending `/start`, the bot will guide you through the registration process:
- **Select Language:** Choose your preferred language (UZ, RU, EN).
- **Enter Name:** Provide your name.
- **Share Contact:** Click the button to share your phone number.

### 2. For Users
- **Request Support:** Click "Connect with Operator" to enter the queue.
- **Chat:** Once an operator is assigned, you can send text, photos, files, and voice messages.
- **End Session:** Use the "Close Chat" button to end the conversation.
- **Rate:** After the chat ends, you will receive a prompt to rate the operator (1-5 stars).
- **History:** View your previous support sessions via the "History" menu.

### 3. For Operators
- **Go Online:** Click "Go Online" to start receiving support requests.
- **Manage Languages:** Select which languages you can support in the "Settings" menu.
- **Handle Chats:** When a user is assigned, chat normally.
- **Take a Break:** Use "Take a Break" to temporarily stop receiving new requests.
- **Statistics:** View your rating and total sessions handled.

### 4. For Admins
Admins have access to a special control panel:
- **Manage Operators:** Set or remove users as operators.
- **User Management:** Block/unblock users by their Chat ID.
- **Session Monitor:** View active and waiting sessions.
- **Broadcast:** Send a message to all registered users.

## 🛠 Tech Stack
- **Language:** Kotlin
- **Framework:** Spring Boot 3.x (with `kotlin-spring` and `kotlin-jpa` plugins)
- **Database:** PostgreSQL
- **ORM:** Spring Data JPA / Hibernate
- **Telegram Library:** [TelegramBots Spring Boot Starter](https://github.com/rubenlagus/TelegramBots)
- **Documentation:** OpenAPI 3 / Swagger UI
- **Build Tool:** Gradle (Kotlin DSL)

## 📋 Prerequisites
- Java 17 or higher
- PostgreSQL Database
- Telegram Bot Token (from [@BotFather](https://t.me/botfather))

## ⚙️ Configuration

Create or update `src/main/resources/application.yml`:

```yaml
telegram:
  bot:
    username: YOUR_BOT_USERNAME
    token: YOUR_BOT_TOKEN

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/support_db
    username: YOUR_DB_USERNAME
    password: YOUR_DB_PASSWORD
  jpa:
    hibernate:
      ddl-auto: update
```

## 🚀 Getting Started

1. **Clone the repository:**
   ```bash
   git clone <repository-url>
   cd support_demo
   ```

2. **Build the project:**
   ```bash
   ./gradlew build -x test
   ```

3. **Run the application:**
   ```bash
   ./gradlew bootRun
   ```

## 📖 API Documentation

Once the application is running, you can access the Swagger UI:
`http://localhost:8080/swagger-ui.html`

### Key API Endpoints

#### 🛠 Admin Endpoints (`/api/admin`)
- `POST /operators`: Assign operator role to a user.
- `DELETE /operators/{chatId}`: Remove operator role.
- `POST /users/block`: Block a user.
- `POST /users/unblock/{chatId}`: Unblock a user.
- `GET /statistics`: System-wide statistics.
- `POST /users/admin/{chatId}`: Promote a user to Admin.

#### 🎧 Operator Endpoints (`/api/operators`)
- `POST /{chatId}/online`: Set operator status to Online.
- `POST /{chatId}/offline`: Set operator status to Offline.
- `PUT /{chatId}/languages`: Update supported languages.
- `GET /{chatId}/statistics`: Individual operator stats.

#### 💬 Session Endpoints (`/api/sessions`)
- `POST /{sessionId}/close`: Close an active session.
- `POST /{sessionId}/reassign`: Reassign a session to another operator.
- `GET /{sessionId}/history`: Get full chat history for a session.
- `GET /active`: List all active sessions.
- `GET /waiting`: List users in the queue.

#### 👤 User Endpoints (`/api/users`)
- `POST /register`: Register a new user (Web/API).
- `GET /{chatId}/sessions`: Get user's session history.

## 🏗 Project Structure
- `com.mukarit.support_demo.entity`: Database models (User, Operator, Session, Message).
- `com.mukarit.support_demo.service`: Business logic for sessions, users, and messaging.
- `com.mukarit.support_demo.telegram.handler`: Specialized handlers for different Telegram update types and roles.
- `com.mukarit.support_demo.controller`: REST controllers for external management.
- `com.mukarit.support_demo.repository`: Data access layer with customized base repository.

## ⚖️ License
This project is licensed under the MIT License.
