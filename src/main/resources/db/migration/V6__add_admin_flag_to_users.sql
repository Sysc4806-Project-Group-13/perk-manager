ALTER TABLE users
ADD COLUMN is_admin BOOLEAN NOT NULL DEFAULT FALSE;

-- Seed a default admin account. The legacy SHA-256 hash is upgraded to PBKDF2
-- automatically when this account successfully logs in.
INSERT INTO users (username, password_hash, is_admin)
VALUES (
    'admin',
    '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918',
    TRUE
);
