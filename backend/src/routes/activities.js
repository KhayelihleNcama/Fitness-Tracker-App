const express = require('express');
const pool = require('../db');

const router = express.Router();

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

function isDateString(value) {
  return typeof value === 'string' && DATE_PATTERN.test(value);
}

function isNonNegativeInt(value) {
  return Number.isInteger(value) && value >= 0;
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

  if (!Number.isInteger(activity_type_id)) {
    return res.status(400).json({ error: 'activity_type_id must be a whole number' });
  }
  if (!isDateString(activity_date)) {
    return res.status(400).json({ error: 'activity_date must look like 2026-12-14' });
  }
  if (![duration_minutes, calories_burned, steps].every(isNonNegativeInt)) {
    return res.status(400).json({ error: 'duration, calories and steps must be whole numbers, 0 or more' });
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
      [req.user.id, activity_type_id, activity_date, duration_minutes, calories_burned, steps, notes]
    );
    res.status(201).json(result.rows[0]);
  } catch (err) {
    if (err.code === '23503') {
      return res.status(400).json({ error: 'Unknown activity type' });
    }
    if (err.code === '22008' || err.code === '22007') {
      return res.status(400).json({ error: 'That date does not exist' });
    }
    console.error(err);
    res.status(500).json({ error: 'Could not save activity' });
  }
});

// GET /api/activities/summary/week  -> 7 days ending on ?end=YYYY-MM-DD (default: server's today)
// The app sends its own local date, so "today" matches the phone's time zone.
router.get('/summary/week', async (req, res) => {
  const { end } = req.query;

  if (end !== undefined && !isDateString(end)) {
    return res.status(400).json({ error: 'end must look like 2026-12-14' });
  }

  try {
    const result = await pool.query(
      `SELECT to_char(d::date, 'YYYY-MM-DD')              AS day,
              COALESCE(SUM(l.steps), 0)::int              AS total_steps,
              COALESCE(SUM(l.calories_burned), 0)::int    AS total_calories,
              COALESCE(SUM(l.duration_minutes), 0)::int   AS total_minutes
       FROM generate_series(
              COALESCE($2::date, CURRENT_DATE) - 6,
              COALESCE($2::date, CURRENT_DATE),
              interval '1 day') AS d
       LEFT JOIN activity_logs l
              ON l.activity_date = d::date
             AND l.user_id = $1
       GROUP BY d
       ORDER BY d`,
      [req.user.id, end ?? null]
    );
    res.json(result.rows);
  } catch (err) {
    if (err.code === '22008' || err.code === '22007') {
      return res.status(400).json({ error: 'That date does not exist' });
    }
    console.error(err);
    res.status(500).json({ error: 'Could not load weekly summary' });
  }
});

// GET /api/activities  (optional: ?date=2026-12-14)
router.get('/', async (req, res) => {
  const { date } = req.query;

  if (date !== undefined && !isDateString(date)) {
    return res.status(400).json({ error: 'date must look like 2026-12-14' });
  }

  const params = [req.user.id];
  let sql = `
    SELECT l.id,
           to_char(l.activity_date, 'YYYY-MM-DD') AS activity_date,
           t.name AS activity_type,
           l.duration_minutes, l.calories_burned, l.steps, l.notes, l.created_at
    FROM activity_logs l
    JOIN activity_types t ON t.id = l.activity_type_id
    WHERE l.user_id = $1`;

  if (date !== undefined) {
    params.push(date);
    sql += ' AND l.activity_date = $2';
  }
  sql += ' ORDER BY l.activity_date DESC, l.created_at DESC';

  try {
    const result = await pool.query(sql, params);
    res.json(result.rows);
  } catch (err) {
    if (err.code === '22008' || err.code === '22007') {
      return res.status(400).json({ error: 'That date does not exist' });
    }
    console.error(err);
    res.status(500).json({ error: 'Could not load activities' });
  }
});

// DELETE /api/activities/:id
router.delete('/:id', async (req, res) => {
  const id = Number(req.params.id);
  if (!Number.isInteger(id) || id <= 0) {
    return res.status(400).json({ error: 'Invalid id' });
  }

  try {
    const result = await pool.query(
      'DELETE FROM activity_logs WHERE id = $1 AND user_id = $2',
      [id, req.user.id]
    );
    if (result.rowCount === 0) {
      return res.status(404).json({ error: 'Activity not found' });
    }
    res.status(204).send();
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not delete activity' });
  }
});

module.exports = router;