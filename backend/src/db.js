const { Pool, types } = require('pg');

// PostgreSQL BIGINT (type 20) arrives as a string by default.
// Our ids are small, so convert them to real numbers for the app.
types.setTypeParser(20, (value) => parseInt(value, 10));

const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
});

module.exports = pool;