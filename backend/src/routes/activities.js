const express = require('express');
const pool = require('../db');

const router = express.Router();

const TEMP_USER_ID = 1; // replaced by the logged-in user once we add authentication
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const MAX_INTEGER_VALUE = 2147483647;

function isNonNegativeInt(value) {
  return Number.isSafeInteger(value) && value >= 0 && value <= MAX_INTEGER_VALUE;
}

function isValidDate(value) {
  if (typeof value !== 'string' || !DATE_PATTERN.test(value)) {
    return false;
  }

  const date = new Date(`${value}T00:00:00.000Z`);
  return Number.isFinite(date.getTime())
    && date.getUTCFullYear() > 0
    && date.toISOString().slice(0, 10) === value;
}

// POST /api/activities  -> add an activity
router.post('/', async (req, res) => {
  const {
    activity_type_id,
    activity_date,
    duration_minutes = 0,
    calories_burned = 0,
    steps = 0,
    notes = null,
  } = req.body ?? {};

  if (!Number.isInteger(activity_type_id) || activity_type_id < 1 || activity_type_id > 32767) {
    return res.status(400).json({ error: 'activity_type_id must be a valid positive whole number' });
  }
  if (!isValidDate(activity_date)) {
    return res.status(400).json({ error: 'activity_date must look like 2026-12-14' });
  }
  if (![duration_minutes, calories_burned, steps].every(isNonNegativeInt)) {
    return res.status(400).json({ error: 'duration, calories and steps must be whole numbers, 0 or more' });
  }
  if (notes !== null && typeof notes !== 'string') {
    return res.status(400).json({ error: 'notes must be text or null' });
  }
  if (duration_minutes === 0 && steps === 0) {
    return res.status(400).json({ error: 'Enter a duration or a step count' });
  }

  try {
    const result = await pool.query(
      `INSERT INTO activity_logs
         (user_id, activity_type_id, activity_date, duration_minutes, calories_burned, steps, notes)
       VALUES ($1, $2, $3, $4, $5, $6, $7)
       RETURNING id, activity_type_id,
                 to_char(activity_date, 'YYYY-MM-DD') AS activity_date,
                 duration_minutes, calories_burned, steps, notes, created_at`,
      [TEMP_USER_ID, activity_type_id, activity_date, duration_minutes, calories_burned, steps, notes]
    );
    res.status(201).json(result.rows[0]);
  } catch (err) {
    if (err.code === '23503') {
      if (err.constraint && err.constraint.includes('activity_type')) {
        return res.status(400).json({ error: 'Unknown activity type' });
      }
      console.error('Foreign key failed (is the test user created?):', err.detail);
      return res.status(500).json({ error: 'User not found in database' });
    }
    if (err.code === '22008' || err.code === '22007') {
      return res.status(400).json({ error: 'That date does not exist' });
    }
    console.error(err);
    res.status(500).json({ error: 'Could not save activity' });
  }
});

// GET /api/activities/summary/week  -> last 7 days, one row per day
router.get('/summary/week', async (req, res) => {
  try {
    const result = await pool.query(
      `SELECT to_char(d::date, 'YYYY-MM-DD')              AS day,
              COALESCE(SUM(l.steps), 0)::int              AS total_steps,
              COALESCE(SUM(l.calories_burned), 0)::int    AS total_calories,
              COALESCE(SUM(l.duration_minutes), 0)::int   AS total_minutes
       FROM generate_series(CURRENT_DATE - 6, CURRENT_DATE, interval '1 day') AS d
       LEFT JOIN activity_logs l
              ON l.activity_date = d::date
             AND l.user_id = $1
       GROUP BY d
       ORDER BY d`,
      [TEMP_USER_ID]
    );
    res.json(result.rows);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not load weekly summary' });
  }
});

// GET /api/activities  (optional: ?date=2026-12-14)
router.get('/', async (req, res) => {
  const { date } = req.query;
  const params = [TEMP_USER_ID];
  let sql = `
    SELECT l.id,
           to_char(l.activity_date, 'YYYY-MM-DD') AS activity_date,
           t.name AS activity_type,
           l.duration_minutes, l.calories_burned, l.steps, l.notes, l.created_at
    FROM activity_logs l
    JOIN activity_types t ON t.id = l.activity_type_id
    WHERE l.user_id = $1`;

  if (date !== undefined) {
    if (!isValidDate(date)) {
      return res.status(400).json({ error: 'date must be a valid date like 2026-12-14' });
    }
    params.push(date);
    sql += ' AND l.activity_date = $2';
  }
  sql += ' ORDER BY l.activity_date DESC, l.created_at DESC';

  try {
    const result = await pool.query(sql, params);
    res.json(result.rows);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not load activities' });
  }
});

module.exports = router;