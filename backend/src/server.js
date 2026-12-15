require('dotenv').config();

const express = require('express');
const cors = require('cors');
const pool = require('./db');
const requireAuth = require('./middleware/requireAuth');
const authRouter = require('./routes/auth');
const activityTypesRouter = require('./routes/activityTypes');
const activitiesRouter = require('./routes/activities');
const goalsRouter = require('./routes/goals');

// Refuse to start without a secret, so tokens can never be signed with "undefined"
if (!process.env.JWT_SECRET || process.env.JWT_SECRET.length < 32) {
  console.error('JWT_SECRET is missing or too short (use at least 32 characters). Check your .env file.');
  process.exit(1);
}

const app = express();

app.use(cors());
app.use(express.json());

app.get('/', (req, res) => {
  res.json({ message: 'Fitness Tracker API is running' });
});

app.get('/health', async (req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ status: 'ok' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ status: 'error', message: 'Database not reachable' });
  }
});

// Public routes
app.use('/api/auth', authRouter);
app.use('/api/activity-types', activityTypesRouter);

// Protected routes: requireAuth runs first and sets req.user.id
app.use('/api/activities', requireAuth, activitiesRouter);
app.use('/api/goals', requireAuth, goalsRouter);

const PORT = process.env.PORT || 3000;

app.listen(PORT, () => {
  console.log(`Server running on http://localhost:${PORT}`);
});