require('dotenv').config();

const express = require('express');
const cors = require('cors');
const pool = require('./db');
const activityTypesRouter = require('./routes/activityTypes');
const activitiesRouter = require('./routes/activities');

const app = express();

app.use(cors());
app.use(express.json());

app.get('/health', async (req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ status: 'ok' });
  } catch (err) {
    console.error(err);
    res.status(500).json({ status: 'error', message: 'Database unreachable' });
  }
});

app.use('/api/activity-types', activityTypesRouter);
app.use('/api/activities', activitiesRouter);

const PORT = process.env.PORT || 3000;

app.listen(PORT, () => {
  console.log(`Server running on http://localhost:${PORT}`);
});
