# BookTree: Tech Stack

**Status:** Draft. Some choices are decided and others are still open.
**Last updated:** 2026-12-15

Feature requirements are in [requirements.md](requirements.md).

Each choice is marked:
- **Decided:** confirmed
- **Tentative:** the current direction, to confirm later
- **Proposed:** recommended but not yet discussed or agreed
- **Open:** not decided

## 1. Guiding principles

- **Match the stack used at work:** Spring Boot REST APIs, MongoDB, containers, OpenShift. Skills and habits should carry over in both directions.
- **Free or as cheap as possible.** Free tiers come first.
- **Low maintenance.** One developer, so managed services are preferred over running servers.
- **Portable.** One Docker image that runs unchanged on a PaaS, OpenShift or Kubernetes, so the host can change without code changes.

## 2. Summary

| Layer | Choice | Status |
|---|---|---|
| Backend language | Java | Decided |
| Backend framework | Spring Boot 4 (REST API) on Java 25, built with Maven | Decided |
| Database | MongoDB | Decided |
| Database hosting | MongoDB Atlas, free tier (M0), from local development onward | Decided |
| Packaging | Docker image | Decided |
| Deployment platform | PaaS | Tentative |
| Which PaaS | Not chosen yet | Open |
| CI/CD | GitHub Actions; images in GitHub Container Registry | Decided |
| Authentication | Google sign-in via Spring Security OAuth2 client; placeholder user in local development | Decided |
| Sessions | Spring Session stored in MongoDB | Proposed |
| Custom domain | Needed before Google sign-in is opened to the public (about $10–15/year) | Proposed |
| Frontend | React, React Flow, d3-hierarchy | Decided |
| Frontend delivery | React build served by Spring Boot (one container) | Decided |
| Image storage | Local disk in development; Cloudflare R2 in production | Decided |
| OpenShift | Optional practice deployment on the Red Hat Developer Sandbox | Proposed |

## 3. Backend

**Spring Boot REST API, written in Java.** *Decided.*

- Uses Spring Data MongoDB for data access.
- Exposes a JSON REST API that the frontend calls.
- Reads all configuration (database URI, storage credentials, and so on) from environment variables, so the same image runs on any host.
- **Java 25 (LTS), Spring Boot 4, Maven.** *Decided.*

## 4. Database

**MongoDB.** *Decided.* Chosen over PostgreSQL to match the stack used at work.

### Data model (draft)

One document per book, linked to its parent by ID. Each user has exactly one tree, so no separate tree document is needed.

```json
{
  "_id": "…",
  "ownerId": "…",
  "title": "…",
  "author": "…",
  "memo": "… or null",
  "rating": 4.5,
  "parentId": "… or null for the root",
  "imageKey": "… or null"
}
```

- **Loading the tree:** one query, `find({ ownerId })`. The tree is built in the app from `parentId` links (d3-hierarchy can build it directly). No `$graphLookup` is needed.
- **Indexes:** `{ ownerId: 1, parentId: 1 }`, plus a **partial unique index** on `ownerId` where `parentId` is null. The database then guarantees one root per user.
- **Rating:** validated as 0.5–5 in steps of 0.5.
- Image files are **not** stored in MongoDB. Only the image's storage key is.

### Tree operations

**Delete book D, promoting child C** (D's parent is P, or none if D is the root):
1. Move D's other children under C: `updateMany({ parentId: D, _id: { $ne: C } }, { parentId: C })`.
2. Move C up to P: `updateOne({ _id: C }, { parentId: P })`.
3. Delete D, then its image.

With no children, D is simply deleted. With one child, that child is C automatically. The work is proportional to D's number of children, not the tree's size. The steps run in a **transaction**, which Atlas supports. Integration tests use a Testcontainers MongoDB, which runs as a single-node replica set, so transactions work there too. The order above also keeps the tree valid if a step fails partway.

**Delete book D with its whole branch:**
1. Load the owner's books (the same single query used to show the tree) and collect D plus every descendant by following `parentId` links.
2. `deleteMany({ ownerId, _id: { $in: [...] } })`.
3. Delete their images from R2 in one batch request (up to 1,000 keys per request).

If an image delete fails, the database is still correct. The leftover file is only wasted storage, and it can be logged or cleaned up later.

**Move book N under new parent T:**
1. Refuse if N is the root.
2. Walk up from T through its `parentId` links. Refuse if N is found, because T is inside N's own branch and the move would create a loop.
3. Set N's `parentId` to T. N's whole branch moves with it, because the children still point to N.

The work is one update plus a walk up the tree's depth.

### Hosting

**MongoDB Atlas free tier (M0).** *Decided.*

- Free and managed: no database server to run.
- Limits to keep in mind: small storage (about 512 MB, plenty for book records), shared resources, and limited backup options on the free tier. Export the data regularly yourself.
- Local development also uses Atlas, not a local database. One free cluster is allowed per Atlas project, so development and production use separate databases on it (`booktree-dev` now, a production database later), each with its own database user limited to that database.
- The app reads the connection string from the `MONGODB_URI` environment variable. Locally it comes from a git-ignored `.env` file.
- Automated tests never connect to Atlas. Unit tests mock the repositories, and integration tests use a Testcontainers MongoDB.

**Considered and not chosen:** PostgreSQL. It would be better for later relational features such as sharing and discovery, but MongoDB was chosen to match work experience.

## 5. Frontend

**React, React Flow and d3-hierarchy.** *Decided.*

- d3-hierarchy computes the tree layout automatically (UI-3 in the requirements).
- React Flow draws books as nodes and the curved lines between them (UI-1, UI-2). It also provides pan and zoom.
- A browser-based tree needs JavaScript whatever the backend language is.

### Delivery

**The React build is served by Spring Boot.** *Decided.*

The frontend is built into static files and bundled into the Spring Boot app. The result is one container, one deployment and no cross-origin (CORS) setup.

- Vite builds the React app into `index.html` plus JS and CSS bundles.
- During `mvn package`, `frontend-maven-plugin` runs the npm build, and the output is copied into Spring Boot's `static/` folder inside the jar.
- Spring Boot serves the files at `/` and the REST API at `/api/**`.
- Any non-API path that isn't a file returns `index.html`, so React's in-browser page routing works when someone refreshes the page.
- In local development, the Vite dev server (port 5173) forwards `/api` calls to Spring Boot (port 8080).

**Considered and not chosen:** nginx serving React and forwarding `/api` to a private Spring Boot service (two containers). It hides the backend's address but costs a second service, and the API is still reachable through nginx. It can be added later without changing app code.

## 6. Authentication

**Google sign-in, using Spring Security's OAuth2 client.** *Decided.* Required before deployment. Local development starts with a placeholder user.

### Built in from the start, so sign-in plugs in later

| Area | Design |
|---|---|
| Current user | One `CurrentUser` service supplies the user ID to all business logic. The `local` profile returns a fixed placeholder user. The production setup returns the signed-in Google user. |
| Queries | Every repository call filters by owner (for example, `findByIdAndOwnerId`). Another user's data returns 404. |
| API | URLs never contain a user ID (`/api/books`, not `/api/users/{id}/books`). The server decides the owner. |
| Images | R2 bucket is private. Keys are `users/{ownerId}/books/{bookId}/…`. Images are served through the API after an ownership check, or by short-lived signed links. |
| React | All API calls go through one fetch helper. A 401 response sends the user to sign in. |
| Tests | A test from day one checks that user A can't read or change user B's books. |
| Safety | The placeholder user is active only in the `local` Spring profile. The app refuses to start if the placeholder is enabled outside that profile. |

### Sign-in flow (once enabled)

- The browser goes to `/oauth2/authorization/google`, the user signs in at Google, and Google sends them back to `/login/oauth2/code/google`.
- On first sign-in, a `users` document is created, keyed by Google's account ID (`sub`).
- The login session is a server-side cookie session. The frontend and API share one domain, so no CORS setup and no tokens in browser storage.
- CSRF protection uses a cookie token that React sends back on changing requests.
- Sessions are stored in MongoDB (Spring Session), so users stay signed in across restarts and multiple instances.
- The Google client ID and secret come from environment variables set on the PaaS.

### Before the first deployment

- Create a Google Cloud project, OAuth consent screen and web OAuth client ID with the production and localhost redirect URLs.
- Add a privacy policy page.
- Get a custom domain, needed to publish the consent screen beyond Google's test-user limit (100 users).
- Reassign any data created locally from the placeholder user to the real account, if it should be kept.

### Cost

Free. Google sign-in with basic permissions (name, email, profile picture) has no charge. The only cost is the custom domain, about $10–15/year.

## 7. Image storage

*Decided.*

| Environment | Storage |
|---|---|
| Local development | Local disk (a mounted folder) |
| Production | Cloudflare R2 (S3-compatible, about 10 GB free, no egress fees) |

- The app stores the file and saves only its key in the book document.
- The bucket is private, and keys are scoped by owner (see section 6, Authentication).
- PaaS containers usually have temporary disks, so production must not rely on local disk.

## 8. Packaging and deployment

### Docker image

*Decided.*

- A multi-stage Dockerfile: build the frontend and backend, then copy the result into a small Java runtime image.
- **Built to OpenShift's rules from the start**, so it runs on OpenShift with no changes:
  - Runs as a non-root user and works with any user ID (writable paths owned by group 0).
  - Listens on port 8080.
  - All configuration comes from environment variables.
  - The container keeps no local state.
- Limits JVM memory so the app fits on small free instances (about 512 MB).
- Local development runs the app directly and connects to the Atlas development database, so Docker Compose isn't needed.

### Deployment platform

**A PaaS.** *Tentative.* Confirm when deployment comes up.

Candidates (prices change often, so check before choosing):

| Platform | Free option | Catch |
|---|---|---|
| Google Cloud Run | Yes; scales to zero | Slow first request after idle (Java cold start) |
| Render | Yes | Sleeps after about 15 min idle, slow to wake. About $7/mo for always-on. |
| Koyeb | Yes; one small instance | Little memory |
| Railway | Trial credit only | About $5/mo Hobby plan |
| Fly.io | No real free tier for new accounts | About $2–5/mo |

**Considered and not chosen:**
- **Self-hosted or managed OpenShift (OKD, ROSA, ARO):** too expensive or too much work for one developer.
- **Oracle OKE free tier (Kubernetes):** possible at $0, but the free Arm allowance was cut to 2 OCPU / 12 GB in 2026. It also needs Arm image builds and likely a Pay As You Go upgrade, and capacity isn't guaranteed. Too much risk and setup compared with a PaaS.

### OpenShift practice (optional)

*Proposed.* Deploy the same image to the free Red Hat Developer Sandbox to practice OpenShift (Deployments, Routes, Secrets). It is not for production: it is time-limited and scales idle workloads down.

## 9. CI/CD

**GitHub Actions.** *Decided.* The details depend on which PaaS is chosen.

| Trigger | Steps |
|---|---|
| Pull request | Build the frontend and backend, run tests (including MongoDB integration tests with Testcontainers) |
| Push to `main` | Run the tests, build the Docker image, push it to GitHub Container Registry (GHCR) tagged with the commit SHA, then deploy |

- **Secrets:** GitHub stores only the registry and deploy credentials (a PaaS token or deploy hook). App settings such as the Atlas URI and R2 keys live in the PaaS's environment variables.
- **Deploy step by PaaS:** a deploy-hook call (Render), `flyctl deploy` (Fly.io), the Railway CLI, or Google's deploy action with keyless sign-in (Cloud Run).

## 10. Open decisions

1. Which PaaS, and whether slow starts after idle are acceptable (free tier) or worth paying about $5–7/month to avoid. *Deferred to the deployment step.*
2. Custom domain: which domain name and registrar. *Needed before Google sign-in is opened to the public.*
