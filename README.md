# CodeAlpha Fitness Tracker

A fitness tracking system: an Android app (Kotlin, Jetpack Compose) backed by a REST API (Node.js, Express) and a PostgreSQL database. Users create an account, log daily activities such as steps, workouts and calories burned, and see daily and weekly progress against their own goals.

Built for the **CodeAlpha App Development Internship, Task 3: Fitness Tracker App**.

**Author:** Khayelihle Ncama

## Project status

| Part | Status |
|---|---|
| Database schema (PostgreSQL) | Done |
| REST API: activity types, add, list, delete, weekly summary | Done |
| REST API: daily goals | Done |
| REST API: authentication (register, login, JWT) | Done |
| Android app: login, Home dashboard, Add Activity, History | Done |

## Features

- Register and log in; every user sees only their own data
- Log activities manually: type, duration, calories burned and steps
- Daily summary of steps, calories and active minutes
- Weekly progress for the last 7 days, with zero-filled days that have no activity
- Personal daily goals for steps, calories and minutes
- Delete mistaken entries, with a confirmation step
- Android app with a Home dashboard (progress bars and a 7-day chart), an Add Activity form and a History list grouped by day
- Input validation in both the app, the API and the database

## System design

### Requirements

**Functional**

- A user can create an account and log in.
- A user can add, view and delete their own activity logs.
- The app shows today's totals and a 7-day summary against the user's goals.
- Data persists between sessions.

**Non-functional**

- Simple, clean UI with visual progress elements (progress bars, bar chart)
- Invalid data is rejected before it reaches storage
- Users can never read or change each other's data
- Secrets (database credentials, token secret) never live in the mobile app or the repository

**Out of scope for version 1:** automatic step counting from phone sensors, push notifications, social features, password reset by email.

### Architecture

```mermaid
flowchart LR
    A[Android app<br/>Kotlin + Jetpack Compose] -->|HTTPS + JSON<br/>Bearer token| B[REST API<br/>Node.js + Express]
    B -->|SQL, parameterized| C[(PostgreSQL)]
```

The app never talks to the database directly. A mobile app cannot safely hold database credentials, because anyone can extract them from the APK. The API is the only component that holds them, and it also validates every request.

### Android app layers (MVVM)

```mermaid
flowchart TB
    UI[UI layer<br/>Compose screens: Login, Home, Add Activity, History]
    VM[ViewModel<br/>validation, totals, UI state]
    REPO[Repository<br/>single source of data]
    API[Retrofit API client<br/>adds the token to requests]
    UI -->|observes state| VM
    VM --> REPO
    REPO --> API
```

Each layer has one job. The UI only displays state, the ViewModel holds the logic, and the repository hides where data comes from. This keeps screens simple and lets the data source change later without rewriting them.

### Authentication flow

```mermaid
sequenceDiagram
    participant App as Android app
    participant API as Express API
    participant DB as PostgreSQL
    App->>API: POST /api/auth/login (email, password)
    API->>DB: Find user by email
    DB-->>API: User row with password hash
    API->>API: bcrypt compare, then sign a JWT
    API-->>App: 200 + token
    App->>API: GET /api/activities (Authorization: Bearer token)
    API->>API: Verify token signature and expiry, read user id
    API->>DB: SELECT ... WHERE user_id = id from token
    DB-->>API: Only this user's rows
    API-->>App: JSON
```

The server keeps no session. The signed token proves who the caller is, and the user id used in every query comes from the token, never from the request body or URL.

### Data flow: logging an activity

```mermaid
sequenceDiagram
    participant U as User
    participant App as Android app
    participant API as Express API
    participant DB as PostgreSQL
    U->>App: Fill form, tap Save
    App->>API: POST /api/activities (JSON + token)
    API->>API: Verify token, validate fields
    API->>DB: INSERT (parameterized query)
    DB-->>API: New row
    API-->>App: 201 Created + saved activity
    App->>API: GET /api/activities/summary/week
    API->>DB: Aggregate last 7 days
    DB-->>API: 7 rows
    API-->>App: JSON
    App-->>U: Updated dashboard
```

### Database design (ERD)

```mermaid
erDiagram
    USERS ||--o{ ACTIVITY_LOGS : logs
    ACTIVITY_TYPES ||--o{ ACTIVITY_LOGS : categorises
    USERS ||--o{ USER_GOALS : sets
    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar display_name
        timestamptz created_at
    }
    ACTIVITY_TYPES {
        smallint id PK
        varchar name UK
        boolean counts_steps
    }
    ACTIVITY_LOGS {
        bigint id PK
        bigint user_id FK
        smallint activity_type_id FK
        date activity_date
        int duration_minutes
        int calories_burned
        int steps
        text notes
        timestamptz created_at
    }
    USER_GOALS {
        bigint id PK
        bigint user_id FK
        int daily_steps_goal
        int daily_calories_goal
        int daily_minutes_goal
        date effective_from
    }
```

### Design decisions

| Decision | Reason |
|---|---|
| `activity_types` is a lookup table | Prevents inconsistent values such as "Running" and "running", and new types need no app update |
| `activity_date` is a `DATE`, `created_at` is a `TIMESTAMPTZ` | The date says which day an activity counts toward, and the timestamp says when it was recorded. Keeping them apart avoids midnight and time-zone bugs |
| `CHECK` constraints on the numbers | The database rejects negative values and empty entries even if the API has a bug |
| `ON DELETE CASCADE` from users | Deleting a user removes their logs and goals |
| Index on `activity_logs (user_id, activity_date)` | Nearly every query filters on exactly these two columns |
| `user_goals.effective_from`; saving goals inserts a new row | Changing a goal today does not rewrite past progress, and goal history is kept |
| Dates returned with `to_char(...)` | Avoids the `pg` driver shifting a DATE to the previous day through time-zone conversion |
| `BIGINT` ids converted to numbers in `db.js` | The driver returns them as strings by default, which breaks typed mobile clients |
| Totals cast with `::int` | `SUM` returns text in `pg`, and the app needs real numbers |
| Weekly summary uses `generate_series` and `LEFT JOIN` | Days with no activity still appear, with zeros, so the chart always has 7 bars |
| Parameterized queries (`$1`, `$2`) | Prevents SQL injection |
| Passwords hashed with bcrypt (`bcryptjs`) | Slow, salted hashing protects passwords if the database leaks |
| Stateless JWT (HS256, 7-day expiry) | No server-side session storage, and stolen tokens stop working eventually |

## API reference

Base URL: `http://localhost:3000`

Protected endpoints need the header `Authorization: Bearer <token>`. The token comes from register or login.

| Method | Endpoint | Description | Token |
|---|---|---|---|
| GET | `/health` | Checks the API and database connection | No |
| POST | `/api/auth/register` | Creates an account and returns a token | No |
| POST | `/api/auth/login` | Returns a token | No |
| GET | `/api/auth/me` | Returns the logged-in user's profile | Yes |
| GET | `/api/activity-types` | Lists activity types | No |
| POST | `/api/activities` | Adds an activity | Yes |
| GET | `/api/activities` | Lists activities, optional `?date=YYYY-MM-DD` | Yes |
| GET | `/api/activities/summary/week` | Totals for each of the last 7 days, ending on optional `?end=YYYY-MM-DD` (the app sends the phone's local date) | Yes |
| DELETE | `/api/activities/:id` | Deletes one of your activities | Yes |
| GET | `/api/goals` | Reads your daily goals (defaults if none saved) | Yes |
| PUT | `/api/goals` | Saves new daily goals, effective from today | Yes |

**Example: register**

```http
POST /api/auth/register
Content-Type: application/json

{
  "email": "you@example.com",
  "password": "at-least-8-characters",
  "display_name": "Your Name"
}
```

Response `201 Created`:

```json
{
  "token": "<jwt>",
  "user": { "id": 1, "email": "you@example.com", "display_name": "Your Name" }
}
```

**Example: add an activity**

```http
POST /api/activities
Authorization: Bearer <token>
Content-Type: application/json

{
  "activity_type_id": 1,
  "activity_date": "2026-12-14",
  "duration_minutes": 30,
  "calories_burned": 300,
  "steps": 4000
}
```

Response `201 Created`:

```json
{
  "id": 1,
  "activity_type_id": 1,
  "activity_date": "2026-12-14",
  "duration_minutes": 30,
  "calories_burned": 300,
  "steps": 4000,
  "notes": null,
  "created_at": "2026-12-14T09:30:00.000Z"
}
```

**Status codes:** `200` OK, `201` created, `204` deleted, `400` invalid input, `401` missing or invalid token or wrong login, `404` not found, `409` email already registered, `500` server error.

**Validation rules**

- Email must be valid and unique. Password must be 8 to 72 bytes.
- `activity_type_id` must exist, and `activity_date` must be a real date in `YYYY-MM-DD` form.
- Duration, calories and steps must be whole numbers of 0 or more, and an entry needs a duration or a step count.
- Goals must be whole numbers from 1 up to a sensible maximum.

## Project structure

```
CodeAlpha_FitnessTracker/
├── backend/
│   ├── sql/
│   │   └── schema.sql          database tables and seed data
│   ├── src/
│   │   ├── db.js               PostgreSQL connection pool
│   │   ├── server.js           Express app and route mounting
│   │   ├── middleware/
│   │   │   └── requireAuth.js  verifies the token, sets req.user
│   │   └── routes/
│   │       ├── auth.js         register, login, me
│   │       ├── activityTypes.js
│   │       ├── activities.js
│   │       └── goals.js
│   ├── .env.example            template for local settings
│   └── package.json
├── android/                    Kotlin + Jetpack Compose app
│   └── app/src/main/java/com/khayelihle/fitnesstracker/
│       ├── MainActivity.kt     navigation and login gate
│       ├── data/               Retrofit client, models, repositories, saved session
│       └── ui/                 screens and ViewModels (Auth, Home, Add, History)
└── README.md
```

## Getting started (backend)

**Requirements:** Node.js 18 or newer, Docker Desktop.

**1. Start PostgreSQL**

```bash
docker run --name fitness-db \
  -e POSTGRES_USER=fitness_user \
  -e POSTGRES_PASSWORD=choose_a_password \
  -e POSTGRES_DB=fitness \
  -p 5433:5432 \
  -v fitness_pgdata:/var/lib/postgresql/data \
  -d postgres:16
```

On Windows PowerShell, end each line with a backtick instead of a backslash.

**2. Configure the environment**

```bash
cd backend
cp .env.example .env
```

Generate a token secret:

```bash
node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"
```

Edit `.env` so the password matches the one above and add the secret:

```
PORT=3000
DATABASE_URL=postgres://fitness_user:choose_a_password@localhost:5433/fitness
JWT_SECRET=paste_the_generated_secret_here
```

The server refuses to start if `JWT_SECRET` is missing or shorter than 32 characters.

**3. Create the tables**

```bash
docker exec -i fitness-db psql -U fitness_user -d fitness < sql/schema.sql
```

PowerShell:

```powershell
Get-Content sql/schema.sql | docker exec -i fitness-db psql -U fitness_user -d fitness
```

**4. Install and run**

```bash
npm install
npm run dev
```

Open `http://localhost:3000/health`. You should see `{"status":"ok"}`.

**5. Try it**

Register, then use the returned token (PowerShell shown):

```powershell
$login = Invoke-RestMethod -Uri http://localhost:3000/api/auth/register -Method Post -ContentType "application/json" -Body '{"email":"you@example.com","password":"password123","display_name":"You"}'
$token = $login.token
Invoke-RestMethod -Uri http://localhost:3000/api/auth/me -Headers @{ Authorization = "Bearer $token" }
```

## Getting started (Android app)

**Requirements:** Android Studio, an Android phone (Android 7 or newer) with USB debugging on, or an emulator. The backend above must be running.

**1. Open the project.** In Android Studio choose **File, Open** and select the `android` folder, then wait for the Gradle sync to finish.

**2. Connect the phone** by USB and accept the "Allow USB debugging" prompt.

**3. Forward the port.** The app calls `http://localhost:3000`, and this command makes the phone's `localhost` reach your computer. Repeat it after unplugging the phone or restarting adb:

```bash
adb reverse tcp:3000 tcp:3000
```

On Windows the adb program is in `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`.

**4. Run** the app from Android Studio, then register an account.

**Using an emulator instead:** change `BASE_URL` in `data/ApiClient.kt` to `http://10.0.2.2:3000/`, which is how an emulator reaches the computer. Plain HTTP is allowed only for `localhost` and `10.0.2.2`, in `res/xml/network_security_config.xml`.

**Android architecture:** MVVM. Compose screens observe a ViewModel, the ViewModel calls a repository, and the repository calls the REST API through Retrofit. The login token is stored with DataStore and attached to every request by an OkHttp interceptor. If the server rejects the token, the app logs the user out automatically.

## Security notes

- `.env` is git-ignored and never committed. `.env.example` holds placeholder values only.
- Passwords are stored only as bcrypt hashes, and hashes are never returned by the API.
- Login returns the same error for a wrong email and a wrong password, and does the same amount of hashing work in both cases, so attackers cannot discover which emails are registered.
- Tokens are signed with HS256, expire after 7 days, and the verifier accepts only HS256, which blocks unsigned "alg: none" tokens.
- Every query on user data filters by the user id taken from the token. Another user's record returns `404`.
- All SQL uses parameterized queries.
- Request data is validated in the API, and the database enforces the same rules with constraints.
- Before a public deployment, add HTTPS, rate limiting on login, and refresh tokens.

## Roadmap

- [x] Database schema and seed data
- [x] Activity endpoints: add, list, delete, weekly summary
- [x] Goals endpoints
- [x] Authentication with JWT, per-user data
- [x] Android app: Login, Home dashboard, Add Activity form, History screen
- [x] Progress bars and weekly bar chart
- [ ] Screen for editing daily goals inside the app
- [ ] Hosted deployment

## About

Part of the CodeAlpha App Development Internship (https://www.codealpha.tech).
