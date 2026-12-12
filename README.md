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

This builds the React app, then starts Spring Boot. Open **http://localhost:8080**: the whole app (React pages and the `/api` endpoints) is served there. Tests don't run with this command.

Check that the backend is up:

```powershell
curl http://localhost:8080/actuator/health
```

`clean` and `install` aren't needed. Run `.\mvnw.cmd clean spring-boot:run` only if something seems stale, for example after deleting or renaming a Java class.

### Seeing frontend changes

The React app is built only when `spring-boot:run` starts. After changing React code, either restart `spring-boot:run`, or, for instant reloads, run the Vite dev server alongside it:

```powershell
cd frontend
npm install     # first time only
npm run dev
```

Then open **http://localhost:5173** instead of 8080. The dev server forwards `/api` requests to the backend on port 8080. Port 5173 is only available while `npm run dev` is running.

### Running the backend only

For faster restarts while working on the backend, skip the React build:

```powershell
.\mvnw.cmd spring-boot:run "-Dskip.npm" "-Dskip.installnodenpm"
```

The `/api` endpoints work as usual. The React pages on port 8080 show the last build, or nothing if the frontend has never been built (for example after `clean`). Use the Vite dev server on port 5173 to see the pages.

## Build the app as one jar

```powershell
.\mvnw.cmd package
java -jar target\booktree-0.0.1-SNAPSHOT.jar
```

The build installs its own copy of Node.js into `frontend/node/` (first run only), builds the React app, and bundles it into the jar. The jar serves the React app at http://localhost:8080 and the API under `/api`.

For a faster backend-only build, skip the frontend:

```powershell
.\mvnw.cmd package "-Dskip.npm" "-Dskip.installnodenpm"
```

## Run the tests

```powershell
.\mvnw.cmd verify
```
