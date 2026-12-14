CREATE TABLE IF NOT EXISTS users (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  email         VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  display_name  VARCHAR(100) NOT NULL,
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS activity_types (
  id           SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name         VARCHAR(50) NOT NULL UNIQUE,
  counts_steps BOOLEAN     NOT NULL DEFAULT false
);

CREATE TABLE IF NOT EXISTS activity_logs (
  id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id          BIGINT   NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  activity_type_id SMALLINT NOT NULL REFERENCES activity_types(id),
  activity_date    DATE     NOT NULL,
  duration_minutes INT      NOT NULL DEFAULT 0 CHECK (duration_minutes >= 0),
  calories_burned  INT      NOT NULL DEFAULT 0 CHECK (calories_burned >= 0),
  steps            INT      NOT NULL DEFAULT 0 CHECK (steps >= 0),
  notes            TEXT,
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (duration_minutes > 0 OR steps > 0)
);

CREATE INDEX IF NOT EXISTS idx_logs_user_date ON activity_logs (user_id, activity_date);

CREATE TABLE IF NOT EXISTS user_goals (
  id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id             BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  daily_steps_goal    INT NOT NULL DEFAULT 10000,
  daily_calories_goal INT NOT NULL DEFAULT 500,
  daily_minutes_goal  INT NOT NULL DEFAULT 30,
  effective_from      DATE NOT NULL DEFAULT CURRENT_DATE
);

INSERT INTO activity_types (name, counts_steps) VALUES
  ('Running', true),
  ('Walking', true),
  ('Gym', false),
  ('Cycling', false),
  ('Yoga', false),
  ('Other', false)
ON CONFLICT (name) DO NOTHING;