-- ============================================================================
-- V10: Advanced Database Seeding for Final Demo
-- Populates a realistic enterprise dataset:
--   - 20 global skills across Backend, Frontend, DevOps, Cloud, Data & Mobile
--   - 30 additional users & employee profiles (35 total with V4 & V6 seeds)
--   - Varied employee_skills (3-5 skills per engineer)
--   - 5 ACTIVE projects, 2 COMPLETED (historical) projects, 1 PLANNED project
--   - Project positions with required skills (project_position_skills) for Smart Match
--   - Active & historical allocations to populate Analytics charts & My Projects
--
-- All seeded demo employees share password: Employee123!
-- Seeded PM (pm2@staffforge.com) shares password: Project123!
-- ============================================================================

-- 1. Global Skills Catalog (20 skills)
INSERT INTO skills (name, category, description)
VALUES
    ('Java', 'Backend', 'Enterprise Java 21 development and JVM ecosystem'),
    ('Spring Boot', 'Backend', 'Microservices and REST APIs with Spring Boot 3'),
    ('PostgreSQL', 'Database', 'Relational database design, indexing, and SQL tuning'),
    ('TypeScript', 'Frontend', 'Strongly-typed JavaScript for scalable web apps'),
    ('Angular', 'Frontend', 'Enterprise single-page applications with Angular 18+'),
    ('React', 'Frontend', 'Component-driven web interfaces with React'),
    ('Docker', 'DevOps', 'Containerization and multi-stage image builds'),
    ('Kubernetes', 'DevOps', 'Container orchestration and cluster operations'),
    ('AWS', 'Cloud', 'Amazon Web Services architecture, ECS, RDS, and S3'),
    ('Python', 'Backend', 'Backend services, scripting, and data engineering'),
    ('Node.js', 'Backend', 'Event-driven server-side JavaScript services'),
    ('Kafka', 'Backend', 'Distributed event streaming and messaging pipelines'),
    ('Redis', 'Database', 'In-memory caching, pub/sub, and session storage'),
    ('Terraform', 'DevOps', 'Infrastructure as Code for cloud provisioning'),
    ('CI/CD', 'DevOps', 'Automated build, test, and deployment pipelines'),
    ('GraphQL', 'Backend', 'Typed API query language and schema federation'),
    ('Go', 'Backend', 'High-concurrency cloud-native backend services'),
    ('Flutter', 'Mobile', 'Cross-platform iOS and Android mobile development'),
    ('Microservices', 'Architecture', 'Distributed systems design and resilience patterns'),
    ('System Design', 'Architecture', 'Scalable enterprise architecture and capacity planning')
ON CONFLICT (name) DO NOTHING;

-- 2. Additional Users (30 realistic company members across roles)
-- Password hashes match V4:
--   Employee123! -> $2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm
--   Project123!  -> $2y$10$dJOAatY3Lhpuo5hoRqIqyOVhFD8O8WbT/0wGvd8ibC6H8igSbuTt6
INSERT INTO users (email, password, first_name, last_name, role, enabled)
VALUES
    ('pm2@staffforge.com',      '$2y$10$dJOAatY3Lhpuo5hoRqIqyOVhFD8O8WbT/0wGvd8ibC6H8igSbuTt6', 'Andrei',   'Marinescu',   'PROJECT_MANAGER',  TRUE),
    ('rm@staffforge.com',       '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Diana',    'Stanescu',    'RESOURCE_MANAGER', TRUE),
    ('hr@staffforge.com',       '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Ioana',    'Georgescu',   'HR',               TRUE),
    ('mihai.v@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Mihai',    'Vasilescu',   'EMPLOYEE',         TRUE),
    ('ana.c@staffforge.com',    '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Ana',      'Constantin',  'EMPLOYEE',         TRUE),
    ('vlad.m@staffforge.com',   '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Vlad',     'Munteanu',    'EMPLOYEE',         TRUE),
    ('cristina.p@staffforge.com','$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Cristina', 'Preda',       'EMPLOYEE',         TRUE),
    ('stefan.d@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Stefan',   'Diaconu',     'EMPLOYEE',         TRUE),
    ('laura.b@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Laura',    'Barbu',       'EMPLOYEE',         TRUE),
    ('bogdan.n@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Bogdan',   'Nistor',      'EMPLOYEE',         TRUE),
    ('raluca.t@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Raluca',   'Tudor',       'EMPLOYEE',         TRUE),
    ('dan.f@staffforge.com',    '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Dan',      'Florea',      'EMPLOYEE',         TRUE),
    ('irina.s@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Irina',    'Stoica',      'EMPLOYEE',         TRUE),
    ('cosmin.l@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Cosmin',   'Lazar',       'EMPLOYEE',         TRUE),
    ('bianca.r@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Bianca',   'Rusu',        'EMPLOYEE',         TRUE),
    ('george.k@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'George',   'Kovacs',      'EMPLOYEE',         TRUE),
    ('simona.a@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Simona',   'Albu',        'EMPLOYEE',         TRUE),
    ('tudor.g@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Tudor',    'Gheorghe',    'EMPLOYEE',         TRUE),
    ('anca.m@staffforge.com',   '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Anca',     'Mihai',       'EMPLOYEE',         TRUE),
    ('florin.o@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Florin',   'Oprea',       'EMPLOYEE',         TRUE),
    ('daria.v@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Daria',    'Voicu',       'EMPLOYEE',         TRUE),
    ('robert.i@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Robert',   'Ilie',        'EMPLOYEE',         TRUE),
    ('teodora.e@staffforge.com','$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Teodora',  'Enache',      'EMPLOYEE',         TRUE),
    ('adrian.p@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Adrian',   'Petrescu',    'EMPLOYEE',         TRUE),
    ('oana.d@staffforge.com',   '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Oana',     'Dobre',       'EMPLOYEE',         TRUE),
    ('victor.c@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Victor',   'Cristea',     'EMPLOYEE',         TRUE),
    ('monica.s@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Monica',   'Sandu',       'EMPLOYEE',         TRUE),
    ('razvan.b@staffforge.com', '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Razvan',   'Badea',       'EMPLOYEE',         TRUE),
    ('eliza.n@staffforge.com',  '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Eliza',    'Neagu',       'EMPLOYEE',         TRUE),
    ('paul.m@staffforge.com',   '$2y$10$ZCwJQ4x9Gt54yjqQUd6iBOWy2J7.RD0SV8Xx.iErL0BRvffJmj3Vm', 'Paul',     'Mocanu',      'EMPLOYEE',         TRUE)
ON CONFLICT (email) DO NOTHING;

-- 3. Employee Profiles for all 30 new users (35 total profiles including V4 & V6)
INSERT INTO employee_profiles (user_id, job_title, department, seniority_level, capacity_percentage, bio)
SELECT u.id, p.job_title, p.department, p.seniority_level, p.capacity_percentage, p.bio
FROM (
    VALUES
        ('pm2@staffforge.com',      'Technical Project Manager',   'Product',       'LEAD',   100, 'Leads cross-functional cloud and payments engineering deliveries.'),
        ('rm@staffforge.com',       'Resource Manager',            'Operations',    'SENIOR', 100, 'Optimizes bench utilization and staffing assignments across accounts.'),
        ('hr@staffforge.com',       'HR Talent Partner',           'HR',            'MID',    100, 'Supports onboarding, skill assessments, and career development.'),
        ('mihai.v@staffforge.com',  'Principal Java Architect',    'Engineering',   'LEAD',    20, 'Designs high-throughput distributed banking and payment microservices.'),
        ('ana.c@staffforge.com',    'Senior Frontend Engineer',    'Engineering',   'SENIOR',  20, 'Specializes in Angular architecture, design systems, and accessibility.'),
        ('vlad.m@staffforge.com',   'Senior Backend Engineer',     'Engineering',   'SENIOR',  40, 'Builds resilient Spring Boot APIs and PostgreSQL data layers.'),
        ('cristina.p@staffforge.com','Lead DevOps Engineer',       'Platform',      'LEAD',    30, 'Automates Kubernetes clusters, Terraform stacks, and CI/CD pipelines.'),
        ('stefan.d@staffforge.com', 'Senior Data Engineer',        'Data',          'SENIOR',  20, 'Builds Python and Kafka streaming analytics pipelines on AWS.'),
        ('laura.b@staffforge.com',  'Full-Stack Engineer',         'Engineering',   'MID',     50, 'Delivers end-to-end features across Angular, TypeScript, and Java.'),
        ('bogdan.n@staffforge.com', 'Backend Java Engineer',       'Engineering',   'MID',     40, 'Focuses on microservices, Redis caching, and API performance.'),
        ('raluca.t@staffforge.com', 'Frontend Angular Developer',  'Engineering',   'MID',     20, 'Crafts responsive dashboards and complex reactive forms in Angular.'),
        ('dan.f@staffforge.com',    'Cloud Infrastructure Engineer','Platform',     'SENIOR',  30, 'Manages multi-region AWS networking, security, and IaC with Terraform.'),
        ('irina.s@staffforge.com',  'Senior Full-Stack Engineer',  'Engineering',   'SENIOR',  50, 'Experienced in React, Node.js, TypeScript, and PostgreSQL.'),
        ('cosmin.l@staffforge.com', 'Go Microservices Engineer',   'Engineering',   'SENIOR',  20, 'Develops low-latency payment gateways and event-driven Go services.'),
        ('bianca.r@staffforge.com', 'Python Analytics Developer',  'Data',          'MID',     40, 'Builds ETL workflows, SQL data models, and analytics APIs.'),
        ('george.k@staffforge.com', 'Site Reliability Engineer',   'Platform',      'MID',     50, 'Maintains Docker/Kubernetes workloads, observability, and CI/CD.'),
        ('simona.a@staffforge.com', 'Frontend React Engineer',     'Engineering',   'MID',     20, 'Builds modern customer portals with React, TypeScript, and GraphQL.'),
        ('tudor.g@staffforge.com',  'Backend Engineer',            'Engineering',   'JUNIOR',  40, 'Contributes to Java Spring Boot services and integration testing.'),
        ('anca.m@staffforge.com',   'Junior Frontend Developer',   'Engineering',   'JUNIOR',  50, 'Works on Angular components, Tailwind styling, and unit tests.'),
        ('florin.o@staffforge.com', 'Senior Mobile Engineer',      'Mobile',        'SENIOR',  20, 'Builds cross-platform mobile banking apps with Flutter and GraphQL.'),
        ('daria.v@staffforge.com',  'Java Backend Engineer',       'Engineering',   'SENIOR', 100, 'Currently on bench after ERP migration; strong Java, Spring Boot & SQL.'),
        ('robert.i@staffforge.com', 'Senior Angular Engineer',     'Engineering',   'SENIOR', 100, 'Available on bench; expert in Angular, TypeScript, and UI architecture.'),
        ('teodora.e@staffforge.com','DevOps & Cloud Engineer',     'Platform',      'MID',    100, 'Available on bench; hands-on with Docker, Kubernetes, AWS & Terraform.'),
        ('adrian.p@staffforge.com', 'Lead Solutions Architect',    'Architecture',  'LEAD',   100, 'Available on bench; specializes in System Design, Java & Microservices.'),
        ('oana.d@staffforge.com',   'Data & Python Engineer',      'Data',          'MID',    100, 'Available on bench; strong Python, PostgreSQL, and Kafka experience.'),
        ('victor.c@staffforge.com', 'Full-Stack TypeScript Dev',   'Engineering',   'MID',    100, 'Available on bench; builds Node.js, React, Angular, and GraphQL apps.'),
        ('monica.s@staffforge.com', 'Junior Java Developer',       'Engineering',   'JUNIOR', 100, 'Available on bench; eager to join backend Spring Boot teams.'),
        ('razvan.b@staffforge.com', 'Mobile Flutter Developer',    'Mobile',        'MID',    100, 'Available on bench after Mercury v1 launch; Flutter and Node.js.'),
        ('eliza.n@staffforge.com',  'Cloud Security & SRE',        'Platform',      'SENIOR',  30, 'Secures AWS workloads, Kubernetes policies, and CI/CD gates.'),
        ('paul.m@staffforge.com',   'Backend Node.js Engineer',    'Engineering',   'MID',     50, 'Develops GraphQL gateways, Node.js APIs, and Redis-backed services.')
) AS p(email, job_title, department, seniority_level, capacity_percentage, bio)
JOIN users u ON u.email = p.email
ON CONFLICT (user_id) DO NOTHING;

-- Adjust V4 test employee profiles so capacity matches their seeded active allocations
UPDATE employee_profiles
SET capacity_percentage = 40
WHERE user_id = (SELECT id FROM users WHERE email = 'angajat1@staffforge.com');

UPDATE employee_profiles
SET capacity_percentage = 50
WHERE user_id = (SELECT id FROM users WHERE email = 'angajat2@staffforge.com');

-- 4. Employee Skills (rich, varied competencies across all engineers)
INSERT INTO employee_skills (employee_profile_id, skill_id, proficiency_level, years_of_experience)
SELECT ep.id, s.id, es.proficiency_level, es.years_of_experience
FROM (
    VALUES
        -- V4 existing employees
        ('angajat1@staffforge.com',  'Java',          'ADVANCED',     5),
        ('angajat1@staffforge.com',  'Spring Boot',   'ADVANCED',     4),
        ('angajat1@staffforge.com',  'PostgreSQL',    'INTERMEDIATE', 4),
        ('angajat1@staffforge.com',  'Docker',        'INTERMEDIATE', 3),
        ('angajat2@staffforge.com',  'TypeScript',    'INTERMEDIATE', 2),
        ('angajat2@staffforge.com',  'Angular',       'INTERMEDIATE', 2),
        ('angajat2@staffforge.com',  'React',         'BEGINNER',     1),
        -- Seeded engineers (allocated)
        ('mihai.v@staffforge.com',   'Java',          'EXPERT',       10),
        ('mihai.v@staffforge.com',   'Spring Boot',   'EXPERT',       8),
        ('mihai.v@staffforge.com',   'Microservices', 'EXPERT',       7),
        ('mihai.v@staffforge.com',   'System Design', 'EXPERT',       9),
        ('mihai.v@staffforge.com',   'PostgreSQL',    'ADVANCED',     8),
        ('ana.c@staffforge.com',     'Angular',       'EXPERT',       7),
        ('ana.c@staffforge.com',     'TypeScript',    'EXPERT',       7),
        ('ana.c@staffforge.com',     'GraphQL',       'ADVANCED',     4),
        ('ana.c@staffforge.com',     'CI/CD',         'INTERMEDIATE', 4),
        ('vlad.m@staffforge.com',    'Java',          'EXPERT',       7),
        ('vlad.m@staffforge.com',    'Spring Boot',   'ADVANCED',     6),
        ('vlad.m@staffforge.com',    'PostgreSQL',    'ADVANCED',     6),
        ('vlad.m@staffforge.com',    'Kafka',         'INTERMEDIATE', 3),
        ('cristina.p@staffforge.com','Kubernetes',    'EXPERT',       7),
        ('cristina.p@staffforge.com','Docker',        'EXPERT',       8),
        ('cristina.p@staffforge.com','Terraform',     'EXPERT',       6),
        ('cristina.p@staffforge.com','AWS',           'ADVANCED',     6),
        ('cristina.p@staffforge.com','CI/CD',         'EXPERT',       8),
        ('stefan.d@staffforge.com',  'Python',        'EXPERT',       7),
        ('stefan.d@staffforge.com',  'Kafka',         'ADVANCED',     5),
        ('stefan.d@staffforge.com',  'PostgreSQL',    'ADVANCED',     6),
        ('stefan.d@staffforge.com',  'AWS',           'ADVANCED',     5),
        ('laura.b@staffforge.com',   'Java',          'INTERMEDIATE', 4),
        ('laura.b@staffforge.com',   'TypeScript',    'ADVANCED',     4),
        ('laura.b@staffforge.com',   'Angular',       'ADVANCED',     4),
        ('laura.b@staffforge.com',   'PostgreSQL',    'INTERMEDIATE', 3),
        ('bogdan.n@staffforge.com',  'Java',          'ADVANCED',     5),
        ('bogdan.n@staffforge.com',  'Spring Boot',   'ADVANCED',     4),
        ('bogdan.n@staffforge.com',  'Redis',         'ADVANCED',     4),
        ('bogdan.n@staffforge.com',  'Docker',        'INTERMEDIATE', 3),
        ('raluca.t@staffforge.com',  'Angular',       'ADVANCED',     5),
        ('raluca.t@staffforge.com',  'TypeScript',    'ADVANCED',     5),
        ('raluca.t@staffforge.com',  'React',         'INTERMEDIATE', 3),
        ('dan.f@staffforge.com',     'AWS',           'EXPERT',       7),
        ('dan.f@staffforge.com',     'Terraform',     'ADVANCED',     5),
        ('dan.f@staffforge.com',     'Kubernetes',    'ADVANCED',     5),
        ('dan.f@staffforge.com',     'Docker',        'ADVANCED',     6),
        ('irina.s@staffforge.com',   'React',         'EXPERT',       6),
        ('irina.s@staffforge.com',   'TypeScript',    'EXPERT',       6),
        ('irina.s@staffforge.com',   'Node.js',       'ADVANCED',     5),
        ('irina.s@staffforge.com',   'PostgreSQL',    'INTERMEDIATE', 4),
        ('cosmin.l@staffforge.com',  'Go',            'EXPERT',       6),
        ('cosmin.l@staffforge.com',  'Kafka',         'ADVANCED',     5),
        ('cosmin.l@staffforge.com',  'Microservices', 'ADVANCED',     5),
        ('cosmin.l@staffforge.com',  'Redis',         'ADVANCED',     4),
        ('bianca.r@staffforge.com',  'Python',        'ADVANCED',     4),
        ('bianca.r@staffforge.com',  'PostgreSQL',    'ADVANCED',     4),
        ('bianca.r@staffforge.com',  'Docker',        'INTERMEDIATE', 2),
        ('george.k@staffforge.com',  'Docker',        'ADVANCED',     4),
        ('george.k@staffforge.com',  'Kubernetes',    'INTERMEDIATE', 3),
        ('george.k@staffforge.com',  'CI/CD',         'ADVANCED',     4),
        ('simona.a@staffforge.com',  'React',         'ADVANCED',     4),
        ('simona.a@staffforge.com',  'TypeScript',    'ADVANCED',     4),
        ('simona.a@staffforge.com',  'GraphQL',       'INTERMEDIATE', 3),
        ('tudor.g@staffforge.com',   'Java',          'INTERMEDIATE', 2),
        ('tudor.g@staffforge.com',   'Spring Boot',   'INTERMEDIATE', 2),
        ('tudor.g@staffforge.com',   'PostgreSQL',    'BEGINNER',     1),
        ('anca.m@staffforge.com',    'Angular',       'INTERMEDIATE', 2),
        ('anca.m@staffforge.com',    'TypeScript',    'INTERMEDIATE', 2),
        ('florin.o@staffforge.com',  'Flutter',       'EXPERT',       6),
        ('florin.o@staffforge.com',  'GraphQL',       'ADVANCED',     4),
        ('florin.o@staffforge.com',  'TypeScript',    'INTERMEDIATE', 4),
        ('eliza.n@staffforge.com',   'AWS',           'EXPERT',       6),
        ('eliza.n@staffforge.com',   'Kubernetes',    'ADVANCED',     5),
        ('eliza.n@staffforge.com',   'CI/CD',         'ADVANCED',     5),
        ('eliza.n@staffforge.com',   'Docker',        'ADVANCED',     6),
        ('paul.m@staffforge.com',    'Node.js',       'ADVANCED',     5),
        ('paul.m@staffforge.com',    'GraphQL',       'ADVANCED',     4),
        ('paul.m@staffforge.com',    'TypeScript',    'ADVANCED',     5),
        ('paul.m@staffforge.com',    'Redis',         'INTERMEDIATE', 3),
        -- Seeded bench engineers (ideal Smart Match candidates!)
        ('daria.v@staffforge.com',   'Java',          'EXPERT',       7),
        ('daria.v@staffforge.com',   'Spring Boot',   'EXPERT',       6),
        ('daria.v@staffforge.com',   'PostgreSQL',    'ADVANCED',     6),
        ('daria.v@staffforge.com',   'Microservices', 'ADVANCED',     5),
        ('daria.v@staffforge.com',   'Docker',        'INTERMEDIATE', 4),
        ('robert.i@staffforge.com',  'Angular',       'EXPERT',       6),
        ('robert.i@staffforge.com',  'TypeScript',    'EXPERT',       6),
        ('robert.i@staffforge.com',  'React',         'ADVANCED',     4),
        ('robert.i@staffforge.com',  'GraphQL',       'INTERMEDIATE', 3),
        ('teodora.e@staffforge.com', 'Docker',        'ADVANCED',     5),
        ('teodora.e@staffforge.com', 'Kubernetes',    'ADVANCED',     4),
        ('teodora.e@staffforge.com', 'AWS',           'ADVANCED',     4),
        ('teodora.e@staffforge.com', 'Terraform',     'INTERMEDIATE', 3),
        ('teodora.e@staffforge.com', 'CI/CD',         'ADVANCED',     4),
        ('adrian.p@staffforge.com',  'System Design', 'EXPERT',       10),
        ('adrian.p@staffforge.com',  'Java',          'EXPERT',       9),
        ('adrian.p@staffforge.com',  'Microservices', 'EXPERT',       8),
        ('adrian.p@staffforge.com',  'AWS',           'ADVANCED',     6),
        ('adrian.p@staffforge.com',  'Kafka',         'ADVANCED',     5),
        ('oana.d@staffforge.com',    'Python',        'ADVANCED',     5),
        ('oana.d@staffforge.com',    'PostgreSQL',    'ADVANCED',     5),
        ('oana.d@staffforge.com',    'Kafka',         'INTERMEDIATE', 3),
        ('oana.d@staffforge.com',    'AWS',           'INTERMEDIATE', 3),
        ('victor.c@staffforge.com',  'TypeScript',    'ADVANCED',     5),
        ('victor.c@staffforge.com',  'Node.js',       'ADVANCED',     4),
        ('victor.c@staffforge.com',  'Angular',       'INTERMEDIATE', 3),
        ('victor.c@staffforge.com',  'React',         'ADVANCED',     4),
        ('victor.c@staffforge.com',  'GraphQL',       'INTERMEDIATE', 3),
        ('monica.s@staffforge.com',  'Java',          'INTERMEDIATE', 2),
        ('monica.s@staffforge.com',  'Spring Boot',   'BEGINNER',     1),
        ('monica.s@staffforge.com',  'PostgreSQL',    'BEGINNER',     1),
        ('razvan.b@staffforge.com',  'Flutter',       'ADVANCED',     4),
        ('razvan.b@staffforge.com',  'Node.js',       'INTERMEDIATE', 3),
        ('razvan.b@staffforge.com',  'TypeScript',    'INTERMEDIATE', 3)
) AS es(email, skill_name, proficiency_level, years_of_experience)
JOIN users u ON u.email = es.email
JOIN employee_profiles ep ON ep.user_id = u.id
JOIN skills s ON s.name = es.skill_name
ON CONFLICT (employee_profile_id, skill_id) DO NOTHING;

-- 5. Projects (5 ACTIVE, 2 COMPLETED historical, 1 PLANNED)
INSERT INTO projects (name, description, start_date, end_date, status, project_manager_id)
SELECT p.name, p.description, p.start_date, p.end_date, p.status, pm.id
FROM (
    VALUES
        ('Phoenix Core Banking Modernization',
         'Re-architecting legacy banking core into resilient Java 21 & Spring Boot microservices with PostgreSQL.',
         CURRENT_DATE - 120, CURRENT_DATE + 180, 'ACTIVE', 'pm@staffforge.com'),
        ('Aurora Cloud Analytics Platform',
         'Real-time event ingestion and self-service executive dashboards built with Python, Kafka, and Angular.',
         CURRENT_DATE - 90, CURRENT_DATE + 150, 'ACTIVE', 'pm@staffforge.com'),
        ('Vanguard Customer Self-Service Portal',
         'Unified enterprise customer portal with React, TypeScript, GraphQL, and Node.js BFF.',
         CURRENT_DATE - 60, CURRENT_DATE + 120, 'ACTIVE', 'pm2@staffforge.com'),
        ('Helios Real-Time Payments Gateway',
         'Low-latency SEPA instant payments settlement engine powered by Go, Kafka, Redis, and Java.',
         CURRENT_DATE - 45, CURRENT_DATE + 210, 'ACTIVE', 'pm2@staffforge.com'),
        ('Nexus Internal DevOps & SRE Automation',
         'Multi-region Kubernetes platform, Terraform modules, and zero-downtime CI/CD automation on AWS.',
         CURRENT_DATE - 30, CURRENT_DATE + 90, 'ACTIVE', 'pm@staffforge.com'),
        ('Atlas Legacy ERP Migration',
         'Completed migration of legacy on-premise ERP workloads to containerized PostgreSQL services.',
         CURRENT_DATE - 320, CURRENT_DATE - 45, 'COMPLETED', 'pm@staffforge.com'),
        ('Mercury Mobile Onboarding v1',
         'Completed initial release of customer mobile onboarding experience in Flutter and Node.js.',
         CURRENT_DATE - 240, CURRENT_DATE - 20, 'COMPLETED', 'pm2@staffforge.com'),
        ('Horizon AI Resource Forecaster',
         'Upcoming predictive staffing and skill-gap forecasting initiative for Q3.',
         CURRENT_DATE + 30, CURRENT_DATE + 210, 'PLANNED', 'pm@staffforge.com')
) AS p(name, description, start_date, end_date, status, pm_email)
JOIN users pm ON pm.email = p.pm_email
WHERE NOT EXISTS (SELECT 1 FROM projects existing WHERE existing.name = p.name);

-- 6. Project Positions (open & staffed roles across projects)
INSERT INTO project_positions (project_id, title, description, seniority_level)
SELECT pr.id, pos.title, pos.description, pos.seniority_level
FROM (
    VALUES
        -- Phoenix Core Banking (ACTIVE)
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'Design and implement core banking APIs in Java 21 & Spring Boot.', 'SENIOR'),
        ('Phoenix Core Banking Modernization',    'Lead Solutions Architect',           'Own distributed transaction patterns and system scalability.',      'LEAD'),
        ('Phoenix Core Banking Modernization',    'Angular UI Engineer',                'Build internal operations console in Angular & TypeScript.',        'MID'),
        -- Aurora Cloud Analytics (ACTIVE)
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'Stream ingestion pipelines using Python, Kafka, and PostgreSQL.',   'SENIOR'),
        ('Aurora Cloud Analytics Platform',       'Senior Angular Dashboard Engineer',  'Interactive analytics dashboards in Angular & TypeScript.',         'SENIOR'),
        ('Aurora Cloud Analytics Platform',       'Cloud Data Infrastructure Engineer', 'Provision AWS data infrastructure with Docker & Terraform.',        'MID'),
        -- Vanguard Customer Portal (ACTIVE)
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'Build responsive customer portal flows and shared UI library.',     'SENIOR'),
        ('Vanguard Customer Self-Service Portal', 'Node.js & GraphQL Backend Engineer', 'Federated GraphQL BFF layer with Redis caching.',                   'MID'),
        ('Vanguard Customer Self-Service Portal', 'Mobile Flutter Specialist',          'Companion mobile views integrated with GraphQL API.',               'SENIOR'),
        -- Helios Payments Gateway (ACTIVE)
        ('Helios Real-Time Payments Gateway',     'Senior Go Payments Engineer',        'High-throughput Go services with Kafka and Redis.',                 'SENIOR'),
        ('Helios Real-Time Payments Gateway',     'Java Integration Engineer',          'Settlement adapters in Java, Spring Boot, and PostgreSQL.',         'MID'),
        ('Helios Real-Time Payments Gateway',     'Junior Backend Developer',           'Support API endpoints, unit tests, and monitoring dashboards.',     'JUNIOR'),
        -- Nexus DevOps & SRE (ACTIVE)
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','Multi-cluster EKS architecture and Terraform automation.',         'LEAD'),
        ('Nexus Internal DevOps & SRE Automation','Senior Cloud Security SRE',          'Hardening AWS clusters, CI/CD security gates, and Docker images.',  'SENIOR'),
        ('Nexus Internal DevOps & SRE Automation','DevOps Platform Engineer',           'Maintain GitHub Actions CI/CD pipelines and container registry.',   'MID'),
        -- Atlas ERP Migration (COMPLETED - Historical)
        ('Atlas Legacy ERP Migration',            'ERP Java Migration Engineer',        'Migrated legacy billing modules to Spring Boot & PostgreSQL.',      'SENIOR'),
        ('Atlas Legacy ERP Migration',            'ERP Frontend Developer',             'Rebuilt admin screens in Angular & TypeScript.',                    'SENIOR'),
        -- Mercury Mobile Onboarding (COMPLETED - Historical)
        ('Mercury Mobile Onboarding v1',          'Flutter Mobile Developer',           'Implemented KYC onboarding screens in Flutter.',                    'MID'),
        ('Mercury Mobile Onboarding v1',          'DevOps Release Engineer',            'Automated mobile & API release pipelines on AWS.',                  'MID'),
        -- Horizon AI Forecaster (PLANNED)
        ('Horizon AI Resource Forecaster',        'Python ML & Data Engineer',          'Forecasting models and data pipelines in Python & PostgreSQL.',     'SENIOR'),
        ('Horizon AI Resource Forecaster',        'Full-Stack Angular Engineer',        'Build forecasting visualization workspace in Angular & TypeScript.','MID')
) AS pos(project_name, title, description, seniority_level)
JOIN projects pr ON pr.name = pos.project_name
WHERE NOT EXISTS (
    SELECT 1 FROM project_positions existing
    WHERE existing.project_id = pr.id AND existing.title = pos.title
);

-- 7. Project Position Required Skills (drives Smart Match scoring!)
INSERT INTO project_position_skills (position_id, skill_id)
SELECT pp.id, s.id
FROM (
    VALUES
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'Java'),
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'Spring Boot'),
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'PostgreSQL'),
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'Microservices'),
        ('Phoenix Core Banking Modernization',    'Lead Solutions Architect',           'System Design'),
        ('Phoenix Core Banking Modernization',    'Lead Solutions Architect',           'Java'),
        ('Phoenix Core Banking Modernization',    'Lead Solutions Architect',           'Microservices'),
        ('Phoenix Core Banking Modernization',    'Angular UI Engineer',                'Angular'),
        ('Phoenix Core Banking Modernization',    'Angular UI Engineer',                'TypeScript'),
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'Python'),
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'Kafka'),
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'PostgreSQL'),
        ('Aurora Cloud Analytics Platform',       'Senior Angular Dashboard Engineer',  'Angular'),
        ('Aurora Cloud Analytics Platform',       'Senior Angular Dashboard Engineer',  'TypeScript'),
        ('Aurora Cloud Analytics Platform',       'Cloud Data Infrastructure Engineer', 'AWS'),
        ('Aurora Cloud Analytics Platform',       'Cloud Data Infrastructure Engineer', 'Docker'),
        ('Aurora Cloud Analytics Platform',       'Cloud Data Infrastructure Engineer', 'Terraform'),
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'React'),
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'TypeScript'),
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'GraphQL'),
        ('Vanguard Customer Self-Service Portal', 'Node.js & GraphQL Backend Engineer', 'Node.js'),
        ('Vanguard Customer Self-Service Portal', 'Node.js & GraphQL Backend Engineer', 'GraphQL'),
        ('Vanguard Customer Self-Service Portal', 'Node.js & GraphQL Backend Engineer', 'Redis'),
        ('Vanguard Customer Self-Service Portal', 'Mobile Flutter Specialist',          'Flutter'),
        ('Vanguard Customer Self-Service Portal', 'Mobile Flutter Specialist',          'GraphQL'),
        ('Helios Real-Time Payments Gateway',     'Senior Go Payments Engineer',        'Go'),
        ('Helios Real-Time Payments Gateway',     'Senior Go Payments Engineer',        'Kafka'),
        ('Helios Real-Time Payments Gateway',     'Senior Go Payments Engineer',        'Redis'),
        ('Helios Real-Time Payments Gateway',     'Java Integration Engineer',          'Java'),
        ('Helios Real-Time Payments Gateway',     'Java Integration Engineer',          'Spring Boot'),
        ('Helios Real-Time Payments Gateway',     'Java Integration Engineer',          'PostgreSQL'),
        ('Helios Real-Time Payments Gateway',     'Junior Backend Developer',           'Java'),
        ('Helios Real-Time Payments Gateway',     'Junior Backend Developer',           'Spring Boot'),
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','Kubernetes'),
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','Terraform'),
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','AWS'),
        ('Nexus Internal DevOps & SRE Automation','Senior Cloud Security SRE',          'AWS'),
        ('Nexus Internal DevOps & SRE Automation','Senior Cloud Security SRE',          'Kubernetes'),
        ('Nexus Internal DevOps & SRE Automation','Senior Cloud Security SRE',          'CI/CD'),
        ('Nexus Internal DevOps & SRE Automation','DevOps Platform Engineer',           'Docker'),
        ('Nexus Internal DevOps & SRE Automation','DevOps Platform Engineer',           'CI/CD'),
        ('Horizon AI Resource Forecaster',        'Python ML & Data Engineer',          'Python'),
        ('Horizon AI Resource Forecaster',        'Python ML & Data Engineer',          'PostgreSQL'),
        ('Horizon AI Resource Forecaster',        'Full-Stack Angular Engineer',        'Angular'),
        ('Horizon AI Resource Forecaster',        'Full-Stack Angular Engineer',        'TypeScript')
) AS req(project_name, position_title, skill_name)
JOIN projects pr ON pr.name = req.project_name
JOIN project_positions pp ON pp.project_id = pr.id AND pp.title = req.position_title
JOIN skills s ON s.name = req.skill_name
ON CONFLICT (position_id, skill_id) DO NOTHING;

-- 8. Active Allocations (across the 5 ACTIVE projects) + Historical Allocations (COMPLETED projects)
INSERT INTO allocations (position_id, user_id, allocation_percentage, start_date, end_date)
SELECT pp.id, u.id, a.allocation_percentage, a.start_date, a.end_date
FROM (
    VALUES
        -- Active allocations on Phoenix Core Banking Modernization
        ('Phoenix Core Banking Modernization',    'Lead Solutions Architect',           'mihai.v@staffforge.com',    80, CURRENT_DATE - 110, CURRENT_DATE + 180),
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'vlad.m@staffforge.com',     60, CURRENT_DATE - 100, CURRENT_DATE + 160),
        ('Phoenix Core Banking Modernization',    'Senior Java Microservices Engineer', 'angajat1@staffforge.com',   60, CURRENT_DATE - 90,  CURRENT_DATE + 150),
        ('Phoenix Core Banking Modernization',    'Angular UI Engineer',                'laura.b@staffforge.com',    50, CURRENT_DATE - 85,  CURRENT_DATE + 140),
        ('Phoenix Core Banking Modernization',    'Angular UI Engineer',                'angajat2@staffforge.com',   50, CURRENT_DATE - 70,  CURRENT_DATE + 120),

        -- Active allocations on Aurora Cloud Analytics Platform
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'stefan.d@staffforge.com',   80, CURRENT_DATE - 85,  CURRENT_DATE + 150),
        ('Aurora Cloud Analytics Platform',       'Senior Data & Kafka Engineer',       'bianca.r@staffforge.com',   60, CURRENT_DATE - 75,  CURRENT_DATE + 130),
        ('Aurora Cloud Analytics Platform',       'Senior Angular Dashboard Engineer',  'ana.c@staffforge.com',      80, CURRENT_DATE - 80,  CURRENT_DATE + 145),
        ('Aurora Cloud Analytics Platform',       'Senior Angular Dashboard Engineer',  'raluca.t@staffforge.com',   80, CURRENT_DATE - 65,  CURRENT_DATE + 125),
        ('Aurora Cloud Analytics Platform',       'Cloud Data Infrastructure Engineer', 'anca.m@staffforge.com',     50, CURRENT_DATE - 50,  CURRENT_DATE + 110),

        -- Active allocations on Vanguard Customer Self-Service Portal
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'irina.s@staffforge.com',    50, CURRENT_DATE - 55,  CURRENT_DATE + 120),
        ('Vanguard Customer Self-Service Portal', 'Senior React & TypeScript Engineer', 'simona.a@staffforge.com',   80, CURRENT_DATE - 50,  CURRENT_DATE + 115),
        ('Vanguard Customer Self-Service Portal', 'Node.js & GraphQL Backend Engineer', 'paul.m@staffforge.com',     50, CURRENT_DATE - 45,  CURRENT_DATE + 110),
        ('Vanguard Customer Self-Service Portal', 'Mobile Flutter Specialist',          'florin.o@staffforge.com',   80, CURRENT_DATE - 40,  CURRENT_DATE + 100),

        -- Active allocations on Helios Real-Time Payments Gateway
        ('Helios Real-Time Payments Gateway',     'Senior Go Payments Engineer',        'cosmin.l@staffforge.com',   80, CURRENT_DATE - 40,  CURRENT_DATE + 200),
        ('Helios Real-Time Payments Gateway',     'Java Integration Engineer',          'bogdan.n@staffforge.com',   60, CURRENT_DATE - 35,  CURRENT_DATE + 190),
        ('Helios Real-Time Payments Gateway',     'Junior Backend Developer',           'tudor.g@staffforge.com',    60, CURRENT_DATE - 30,  CURRENT_DATE + 180),

        -- Active allocations on Nexus Internal DevOps & SRE Automation
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','cristina.p@staffforge.com',70, CURRENT_DATE - 28,  CURRENT_DATE + 90),
        ('Nexus Internal DevOps & SRE Automation','Lead Kubernetes & Terraform Engineer','dan.f@staffforge.com',     70, CURRENT_DATE - 25,  CURRENT_DATE + 90),
        ('Nexus Internal DevOps & SRE Automation','Senior Cloud Security SRE',          'eliza.n@staffforge.com',    70, CURRENT_DATE - 20,  CURRENT_DATE + 85),
        ('Nexus Internal DevOps & SRE Automation','DevOps Platform Engineer',           'george.k@staffforge.com',   50, CURRENT_DATE - 18,  CURRENT_DATE + 80),

        -- Historical allocations on Atlas Legacy ERP Migration (COMPLETED - creates realistic bench history!)
        ('Atlas Legacy ERP Migration',            'ERP Java Migration Engineer',        'daria.v@staffforge.com',   100, CURRENT_DATE - 300, CURRENT_DATE - 45),
        ('Atlas Legacy ERP Migration',            'ERP Java Migration Engineer',        'adrian.p@staffforge.com',   80, CURRENT_DATE - 280, CURRENT_DATE - 60),
        ('Atlas Legacy ERP Migration',            'ERP Java Migration Engineer',        'angajat1@staffforge.com',   50, CURRENT_DATE - 290, CURRENT_DATE - 95),
        ('Atlas Legacy ERP Migration',            'ERP Frontend Developer',             'robert.i@staffforge.com',  100, CURRENT_DATE - 270, CURRENT_DATE - 45),
        ('Atlas Legacy ERP Migration',            'ERP Frontend Developer',             'victor.c@staffforge.com',   80, CURRENT_DATE - 250, CURRENT_DATE - 50),

        -- Historical allocations on Mercury Mobile Onboarding v1 (COMPLETED)
        ('Mercury Mobile Onboarding v1',          'Flutter Mobile Developer',           'razvan.b@staffforge.com',  100, CURRENT_DATE - 220, CURRENT_DATE - 20),
        ('Mercury Mobile Onboarding v1',          'Flutter Mobile Developer',           'angajat2@staffforge.com',   60, CURRENT_DATE - 200, CURRENT_DATE - 75),
        ('Mercury Mobile Onboarding v1',          'DevOps Release Engineer',            'teodora.e@staffforge.com',  80, CURRENT_DATE - 210, CURRENT_DATE - 30),
        ('Mercury Mobile Onboarding v1',          'DevOps Release Engineer',            'oana.d@staffforge.com',     60, CURRENT_DATE - 190, CURRENT_DATE - 25)
) AS a(project_name, position_title, user_email, allocation_percentage, start_date, end_date)
JOIN projects pr ON pr.name = a.project_name
JOIN project_positions pp ON pp.project_id = pr.id AND pp.title = a.position_title
JOIN users u ON u.email = a.user_email
WHERE NOT EXISTS (
    SELECT 1 FROM allocations existing
    WHERE existing.position_id = pp.id AND existing.user_id = u.id
);
