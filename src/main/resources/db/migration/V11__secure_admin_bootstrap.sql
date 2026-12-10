-- V6 and V4 introduced public sample accounts with published credentials.
-- Keep their rows and relationships so existing demo data is preserved, but
-- disable those credentials. The normal login verifier rejects this marker.
-- A real initial administrator can be provisioned from runtime environment
-- variables by AdminBootstrapRunner after the migrations finish.
UPDATE users
   SET is_admin = FALSE,
       password_hash = 'DISABLED_PUBLIC_SEED_ACCOUNT'
 WHERE lower(username) IN ('admin', 'username');
