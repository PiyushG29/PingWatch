# PingWatch

PingWatch is a small uptime monitoring application. Users can create projects, add website or API monitors, view recent checks, track incidents, invite team members, and publish a public status page.

The application has a Vue frontend and a Spring Boot API. MySQL stores users, projects, monitors, check history, incidents, invitations, and refresh sessions.

## Technology

### Frontend

- Vue 3 with TypeScript
- Vite
- Pinia
- Vue Router
- Axios
- PrimeVue with the Aura theme
- Chart.js for response-time charts

### Backend

- Java 21
- Spring Boot 3.4
- Spring Web and REST controllers
- Spring Security
- Spring Data JPA and Hibernate
- Flyway database migrations
- Spring Mail
- JWT for access tokens

### Local services

- MySQL 8.4
- Mailpit

## Project layout

```text
backend/
  src/main/java/com/pingwatch/
    controller/    REST endpoints
    dto/           request and response records
    entity/        JPA entities and relationships
    enums/         shared status and role enums
    exception/     application exceptions and global error handling
    repository/    Spring Data repositories and JPQL queries
    security/      JWT and Spring Security configuration
    service/       application and monitoring logic
  src/main/resources/
    application.yml
    db/migration/ Flyway scripts

frontend/
  src/
    api/           Axios API clients
    components/    shared Vue components
    composables/   reusable Composition API functions
    router/        Vue Router configuration
    stores/        Pinia stores
    types/         TypeScript models
    views/         route pages
```

## Requirements

- Java 21
- Maven
- Node.js and npm
- Docker Desktop

## Start MySQL and Mailpit

Run this command from the project root, where `docker-compose.yml` is located:

```bash
docker compose up -d
```

The services use these local ports:

- MySQL: `localhost:3307`
- Mailpit SMTP: `localhost:1025`
- Mailpit web inbox: <http://localhost:8025>

## Start the backend

Open a terminal in `backend`:

```bash
mvn spring-boot:run
```

The API runs at <http://localhost:8080>.

## Start the frontend

Open another terminal in `frontend`:

```bash
npm install
npm run dev
```

The frontend runs at <http://localhost:5173>. Vite sends `/api` requests to the backend on port 8080.

For a production build:

```bash
npm run build
```
