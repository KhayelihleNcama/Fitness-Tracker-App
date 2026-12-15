const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const pool = require('../db');
const requireAuth = require('../middleware/requireAuth');

const router = express.Router();

const BCRYPT_COST = 10;
const TOKEN_LIFETIME = '7d';
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Used when an email is not found, so a wrong email takes as long to reject
// as a wrong password. This stops attackers from guessing which emails exist.
const DUMMY_HASH = bcrypt.hashSync('not-a-real-password', BCRYPT_COST);

function createToken(userId) {
  return jwt.sign({}, process.env.JWT_SECRET, {
    subject: String(userId),
    expiresIn: TOKEN_LIFETIME,
    algorithm: 'HS256',
  });
}

function publicUser(row) {
  return { id: row.id, email: row.email, display_name: row.display_name };
}

// POST /api/auth/register
router.post('/register', async (req, res) => {
  const { email, password, display_name } = req.body ?? {};

  if (typeof email !== 'string' || !EMAIL_PATTERN.test(email.trim()) || email.length > 255) {
    return res.status(400).json({ error: 'Enter a valid email address' });
  }
  if (typeof password !== 'string' || password.length < 8) {
    return res.status(400).json({ error: 'Password must be at least 8 characters' });
  }
  // bcrypt only reads the first 72 bytes, so longer passwords are refused
  if (Buffer.byteLength(password, 'utf8') > 72) {
    return res.status(400).json({ error: 'Password must be 72 bytes or fewer' });
  }
  if (typeof display_name !== 'string' || display_name.trim().length < 1 || display_name.trim().length > 100) {
    return res.status(400).json({ error: 'Name must be 1 to 100 characters' });
  }

  const cleanEmail = email.trim().toLowerCase();

  try {
    const passwordHash = await bcrypt.hash(password, BCRYPT_COST);
    const result = await pool.query(
      `INSERT INTO users (email, password_hash, display_name)
       VALUES ($1, $2, $3)
       RETURNING id, email, display_name`,
      [cleanEmail, passwordHash, display_name.trim()]
    );
    const user = publicUser(result.rows[0]);
    res.status(201).json({ token: createToken(user.id), user });
  } catch (err) {
    if (err.code === '23505') {
      return res.status(409).json({ error: 'An account with that email already exists' });
    }
    console.error(err);
    res.status(500).json({ error: 'Could not create account' });
  }
});

// POST /api/auth/login
router.post('/login', async (req, res) => {
  const { email, password } = req.body ?? {};

  if (typeof email !== 'string' || typeof password !== 'string') {
    return res.status(400).json({ error: 'Email and password are required' });
  }

  try {
    const result = await pool.query(
      'SELECT id, email, display_name, password_hash FROM users WHERE email = $1',
      [email.trim().toLowerCase()]
    );
    const row = result.rows[0];

    // Always run one bcrypt comparison, whether or not the user exists
    const matches = await bcrypt.compare(password, row ? row.password_hash : DUMMY_HASH);

    if (!row || !matches) {
      return res.status(401).json({ error: 'Invalid email or password' });
    }

    const user = publicUser(row);
    res.json({ token: createToken(user.id), user });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not log in' });
  }
});

// GET /api/auth/me  -> who does this token belong to?
router.get('/me', requireAuth, async (req, res) => {
  try {
    const result = await pool.query(
      'SELECT id, email, display_name FROM users WHERE id = $1',
      [req.user.id]
    );
    if (result.rows.length === 0) {
      return res.status(401).json({ error: 'Account no longer exists' });
    }
    res.json(publicUser(result.rows[0]));
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Could not load profile' });
  }
});

module.exports = router;