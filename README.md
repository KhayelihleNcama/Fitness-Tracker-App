Fitness Tracker

A fitness tracking system: an Android app (Kotlin, Jetpack Compose) backed by a REST API (Node.js, Express) and a PostgreSQL database. Users log daily activities such as steps, workouts and calories burned, and see daily and weekly progress.

Built for the **CodeAlpha App Development Internship, Task 3: Fitness Tracker App**.

**Author:** Khayelihle Ncama

## Project status

| Part | Status |
|---|---|
| Database schema (PostgreSQL) | Done |
| REST API: activity types, add, list, delete, weekly summary | Done |
| REST API: goals | Planned |
| REST API: authentication (register and login) | Planned |
| Android app (Compose UI, Retrofit, ViewModel) | In progress |

## Features

- Log activities manually: type, duration, calories burned and steps
- Daily summary of steps, calories and active minutes
- Weekly progress for the last 7 days, with zero-filled days that have no activity
- Delete mistaken entries
- Input validation in both the API and the database

## System design

### Requirements

**Functional**

- A user can add, view and delete activity logs.
- The app shows today's totals and a 7-day summary.
- Data persists between sessions.

**Non-functional**

- Simple, clean UI with visual progress elements (progress bars, bar chart)
- Invalid data is rejected before it reaches storage
- Secrets (database credentials) never live in the mobile app or the repository

**Out of scope for version 1:** automatic step counting from phone sensors, push notifications, social features.

### Architecture

```mermaid
flowchart LR
    A[Android app<br/>Kotlin + Jetpack Compose] -->|HTTPS + JSON| B[REST API<br/>Node.js + Express]
    B -->|SQL, parameterized| C[(PostgreSQL)]
```

The app never talks to the database directly. A mobile app cannot safely hold database credentials, because anyone can extract them from the APK. The API is the only component that holds them, and it also validates every request.

### Android app layers (MVVM)

```mermaid
flowchart TB
    UI[UI layer<br/>Compose screens: Home, Add Activity, History]
    VM[ViewModel<br/>validation, totals, UI state]
    REPO[Repository<br/>single source of data]
    API[Retrofit API client]
    UI -->|observes state| VM
    VM --> REPO
    REPO --> API
```

Each layer has one job. The UI only displays state, the ViewModel holds the logic, and the repository hides where data comes from. This keeps screens simple and lets the data source change later (for example, adding a local cache) without rewriting them.

### Data flow: logging an activity

```mermaid
sequenceDiagram
    participant U as User
    participant App as Android app
    participant API as Express API
    participant DB as PostgreSQL
    U->>App: Fill form, tap Save
    App->>API: POST /api/activities (JSON)
    API->>API: Validate fields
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
| `user_goals.effective_from` | Changing a goal today does not rewrite past progress |
| Dates returned with `to_char(...)` | Avoids the `pg` driver shifting a DATE to the previous day through time-zone conversion |
| Totals cast with `::int` | `SUM` returns text in `pg`, and the app needs real numbers |
| Weekly summary uses `generate_series` and `LEFT JOIN` | Days with no activity still appear, with zeros, so the chart always has 7 bars |
| Parameterized queries (`$1`, `$2`) | Prevents SQL injection |

## API reference

Base URL: `http://localhost:3000`

| Method | Endpoint | Description | Status |
|---|---|---|---|
| GET | `/health` | Checks the API and database connection | Done |
| GET | `/api/activity-types` | Lists activity types | Done |
| POST | `/api/activities` | Adds an activity | Done |
| GET | `/api/activities` | Lists activities, optional `?date=YYYY-MM-DD` | Done |
| GET | `/api/activities/summary/week` | Totals for each of the last 7 days | Done |
| DELETE | `/api/activities/:id` | Deletes an activity | Done |
| GET, PUT | `/api/goals` | Reads and updates daily goals | Planned |
| POST | `/api/auth/register`, `/api/auth/login` | Account creation and login (JWT) | Planned |

**Example: add an activity**

```http
POST /api/activities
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

**Status codes:** `200` OK, `201` created, `204` deleted, `400` invalid input, `404` not found, `500` server error.

**Validation rules:** `activity_type_id` must exist, `activity_date` must be a real date in `YYYY-MM-DD` form, duration, calories and steps must be whole numbers of 0 or more, and an entry needs a duration or a step count.

## Project structure

```
CodeAlpha_FitnessTracker/
├── backend/
│   ├── sql/
│   │   └── schema.sql          database tables and seed data
│   ├── src/
│   │   ├── db.js               PostgreSQL connection pool
│   │   ├── server.js           Express app and route mounting
│   │   └── routes/
│   │       ├── activityTypes.js
│   │       └── activities.js
│   ├── .env.example            template for local settings
│   └── package.json
├── android/                    Kotlin + Jetpack Compose app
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

Edit `.env` so the password matches the one above:

```
PORT=3000
DATABASE_URL=postgres://fitness_user:choose_a_password@localhost:5433/fitness
```

**3. Create the tables**

```bash
docker exec -i fitness-db psql -U fitness_user -d fitness < sql/schema.sql
```

PowerShell:

```powershell
Get-Content sql/schema.sql | docker exec -i fitness-db psql -U fitness_user -d fitness
```

**4. Create a development user** (until authentication is added, the API acts as user 1)

```bash
docker exec -it fitness-db psql -U fitness_user -d fitness -c "INSERT INTO users (email, password_hash, display_name) VALUES ('test@example.com', 'placeholder', 'Test User');"
```

**5. Install and run**

```bash
npm install
npm run dev
```

Open `http://localhost:3000/health`. You should see `{"status":"ok"}`.

## Security notes

- `.env` is git-ignored and never committed. `.env.example` holds placeholder values only.
- All SQL uses parameterized queries.
- Passwords will be stored as hashes only (bcrypt), never as plain text.
- Request data is validated in the API, and the database enforces the same rules with constraints.

## Roadmap

- [x] Database schema and seed data
- [x] Activity endpoints: add, list, delete, weekly summary
- [ ] Goals endpoints
- [ ] Authentication with JWT, replacing the temporary user
- [ ] Android app: Home dashboard, Add Activity form, History screen
- [ ] Progress bars and weekly bar chart
- [ ] Hosted deployment

## About

Part of the CodeAlpha App Development Internship (https://www.codealpha.tech).
