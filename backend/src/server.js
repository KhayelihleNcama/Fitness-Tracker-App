require('dotenv').config();

const express = require('express');
const cors = require('cors');
const pool = require('./db');

const app = express();

app.use(cors())
app.use(express.json());

app.get('/health', async (req, res) => {
  try{
    await pool.query('SELECT 1');
    res.json({ status: 'ok' });
  }catch (err)
  {
    console.error(err);
    res.status(500).json({ status: 'error', message: 'Database unreachable' });
  }
});

const PORT = process.env.PORT || 3000;

app.listen(PORT, () => 
{
  console.log(`Server running on http://localhost:${PORT}`);

});

