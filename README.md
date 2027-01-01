# BookTree

A web app that records your reading history as a tree: each book branches into other books you feel are connected to it.

Design documents are in [architecture/](architecture/).

## Prerequisites

- Java 25 (for example, Eclipse Temurin 25), with `JAVA_HOME` set
- Node.js 22.12 or later (only needed to run the frontend dev server)

Maven doesn't need to be installed. The project includes the Maven Wrapper (`mvnw`), which downloads the right Maven version on first use.

## Configure the database

The app stores data in MongoDB Atlas. It reads the connection string from `MONGODB_URI` and won't start without it.

1. Copy `.env.example` to `.env` in the project root. `.env` is git-ignored, so the password stays out of the repository.
2. Set `MONGODB_URI` to the Atlas connection string for the app's database user, with the database name after `.net/`:
   ```
   MONGODB_URI=mongodb+srv://booktree-app:<password>@<cluster-host>/booktree-dev?retryWrites=true&w=majority&appName=book-tree
   ```
   If the password contains special characters such as `@`, `:` or `/`, URL-encode them.
3. In Atlas, under **Network Access**, allow your current IP address.

Spring Boot reads `.env` from the working directory, so run the app from the project root. A real `MONGODB_URI` environment variable also works and takes precedence over `.env`.

## Configure image storage

Cover images are stored in a private Cloudflare R2 bucket. The app won't start without these settings.

1. In the Cloudflare dashboard, turn on R2 and create a bucket named `booktree-covers-dev`. Leave public access off and don't specify a jurisdiction.
2. Create an R2 API token with the **Object Read & Write** permission, limited to that bucket.
3. Set these in `.env`, next to `MONGODB_URI`:
   ```
   R2_ENDPOINT=https://<account-id>.r2.cloudflarestorage.com
   R2_BUCKET=booktree-covers-dev
   R2_ACCESS_KEY_ID=<access-key-id>
   R2_SECRET_ACCESS_KEY=<secret-access-key>
   ```
   The endpoint doesn't include the bucket name.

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

The response lists `mongo` with status `UP` when the database connection works.

### API docs and Postman

With the `local` profile, the API is documented at:

- **Swagger UI:** http://localhost:8080/swagger-ui.html, where you can browse the endpoints and send requests
- **OpenAPI spec:** http://localhost:8080/v3/api-docs (JSON)

Both are generated from the controllers by springdoc, and are turned off in every other profile.

For Postman, import [postman/BookTree.postman_collection.json](postman/BookTree.postman_collection.json). It has a sample request for each endpoint, with example responses and tests. The `baseUrl` collection variable defaults to `http://localhost:8080`.

### Sample data

To fill an empty tree with about 15 sample books, add this line to `.env` and restart:

```
booktree.sample-data.enabled=true
```

It only adds books when the local placeholder user has none, so it's safe to leave on. It works only with the `local` profile.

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
.\mvnw.cmd test      # unit tests only; no database or Docker needed
.\mvnw.cmd verify    # unit tests, then integration tests (*IT)
```

Integration tests start a temporary MongoDB and a fake S3 server ([S3Mock](https://github.com/adobe/S3Mock)) with [Testcontainers](https://testcontainers.com/), so **Docker must be running** (for example, Docker Desktop). No test connects to Atlas or R2.
