const express = require('express');
const pool = require('../db');

const router = express.Router();

const DEFAULT_GOALS = {
  daily_steps_goal: 10000,
  daily_calories_goal: 500,
  daily_minutes_goal: 30,
};

// Upper limits stop silly values like 99999999 steps
const MAX_VALUES = {
  daily_steps_goal: 100000,
  daily_calories_goal: 20000,
  daily_minutes_goal: 1440, // minutes in a day
};

// GET /api/goals  -> the goals that apply today (or the defaults if none are saved)
router.get('/', async (req, res) => {
  try {
    const result = await pool.query(
      `SELECT daily_steps_goal, daily_calories_goal, daily_minutes_goal
       FROM user_goals
       WHERE user_id = $1 AND effective_from <= CURRENT_DATE
       ORDER BY effective_from DESC, id DESC
       LIMIT 1`,
      [req.user.id]
    );
    res.json(result.rows[0] ?? DEFAULT_GOALS);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not load goals' });
  }
});

// PUT /api/goals  -> save new goals, effective from today
router.put('/', async (req, res) => {
  const body = req.body ?? {};
  const goals = {};

  for (const key of Object.keys(DEFAULT_GOALS)) {
    const value = body[key];
    if (!Number.isInteger(value) || value < 1 || value > MAX_VALUES[key]) {
      return res
        .status(400)
        .json({ error: `${key} must be a whole number between 1 and ${MAX_VALUES[key]}` });
    }
    goals[key] = value;
  }

  try {
    const result = await pool.query(
      `INSERT INTO user_goals
         (user_id, daily_steps_goal, daily_calories_goal, daily_minutes_goal)
       VALUES ($1, $2, $3, $4)
       RETURNING daily_steps_goal, daily_calories_goal, daily_minutes_goal`,
      [req.user.id, goals.daily_steps_goal, goals.daily_calories_goal, goals.daily_minutes_goal]
    );
    res.json(result.rows[0]);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not save goals' });
  }
});

module.exports = router;