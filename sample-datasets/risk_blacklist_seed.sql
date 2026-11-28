-- Seed internal blacklist hits for live reachable risk-demo targets
INSERT INTO blacklist_records (indicator_value, domain, source, status, reason, added_by, created_at)
VALUES
  ('https://demo.testfire.net/login.jsp', 'demo.testfire.net', 'INTERNAL', 'BLACKLISTED', 'Simulated banking phishing test target (multi-complaint correlation)', 'CyberPatrol Risk Demo', NOW()),
  ('http://testphp.vulnweb.com/login.php', 'testphp.vulnweb.com', 'INTERNAL', 'REPORTED', 'Insecure HTTP credential form test target', 'CyberPatrol Risk Demo', NOW());
