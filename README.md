# BookTree

A web app that records your reading history as a tree: each book branches into other books you feel are connected to it.

Design documents are in [architecture/](architecture/).

## Prerequisites

- Java 25 (for example, Eclipse Temurin 25), with `JAVA_HOME` set
- Node.js 22.12 or later (only needed to run the frontend dev server)

Maven doesn't need to be installed. The project includes the Maven Wrapper (`mvnw`), which downloads the right Maven version on first use.

## Run locally

The app runs with the `local` Spring profile by default.

```powershell
.\mvnw.cmd spring-boot:run      # Windows (PowerShell)
./mvnw spring-boot:run          # macOS, Linux, Git Bash
```

The backend starts on http://localhost:8080. Check that it's up:

```powershell
curl http://localhost:8080/actuator/health
```

### Frontend dev server

For instant reloads while working on the React app, run the Vite dev server alongside the backend:

```powershell
cd frontend
npm install     # first time only
npm run dev
```

Open http://localhost:5173. The dev server forwards `/api` requests to the backend on port 8080.

## Run the tests

```powershell
.\mvnw.cmd verify
```
