-- Adding an admin2 testing account to view admin privileges as 
-- original admin account was removed before other admins could be taken in place
-- so we decided to add one back rather than go through azure so admin access can still
-- be tested localled
INSERT INTO users (username, password_hash, is_admin)
VALUES (
    'admin2',
    'pbkdf2$210000$Mipkc83KkcvzE6ywBrZC9g==$LnmhLZ72qYX1xxNLP+bko+dQuZvWClZrylNg8M2g6U0=',
    TRUE
)
ON CONFLICT (username) DO UPDATE
SET password_hash = EXCLUDED.password_hash,
    is_admin = TRUE;
