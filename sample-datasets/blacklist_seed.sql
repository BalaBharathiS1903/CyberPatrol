-- Optional seed records for internal blacklist testing in MySQL 8
INSERT INTO blacklist_records (indicator_value, domain, source, status, reason, added_by, created_at)
VALUES
  ('https://sbi-kyc-update-alert.xyz/login', 'sbi-kyc-update-alert.xyz', 'INTERNAL', 'BLACKLISTED', 'Confirmed banking KYC phishing site', 'CyberPatrol Seed', NOW()),
  ('https://titan-fx-profit-club.top', 'titan-fx-profit-club.top', 'INTERNAL', 'REPORTED', 'Multiple NCRP investment fraud reports', 'CyberPatrol Seed', NOW()),
  ('https://example.org', 'example.org', 'INTERNAL', 'BENIGN', 'RFC reserved benign test domain', 'CyberPatrol Seed', NOW());
