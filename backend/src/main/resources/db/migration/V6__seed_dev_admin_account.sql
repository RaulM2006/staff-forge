-- Development Admin account for local testing
-- Email: dev@staffforge.com
-- Password: password

INSERT INTO users (email, password, first_name, last_name, role, enabled)
VALUES (
    'dev@staffforge.com',
    '$2a$10$leLRaYLQj3IJ.b70mrn/0.QGkr4XuzvJhmibncrzl6nrwFxJ/eC3a',
    'Dev',
    'Admin',
    'ADMIN',
    TRUE
)
ON CONFLICT (email) DO NOTHING;

INSERT INTO employee_profiles (user_id, job_title, department, seniority_level, capacity_percentage, bio)
SELECT
    u.id,
    'Dev Administrator',
    'Engineering',
    'LEAD',
    100,
    'Local development admin account.'
FROM users u
WHERE u.email = 'dev@staffforge.com'
ON CONFLICT (user_id) DO NOTHING;
