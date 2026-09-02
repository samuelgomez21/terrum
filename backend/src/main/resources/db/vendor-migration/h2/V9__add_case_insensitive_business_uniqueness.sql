ALTER TABLE users
    ADD COLUMN email_lower VARCHAR(180) GENERATED ALWAYS AS (LOWER(email));

CREATE UNIQUE INDEX uq_users_email_lower ON users (email_lower);

ALTER TABLE lots
    ADD COLUMN code_lower VARCHAR(40) GENERATED ALWAYS AS (LOWER(code));

CREATE UNIQUE INDEX uq_lots_project_code_lower ON lots (project_id, code_lower);

ALTER TABLE projects
    ADD COLUMN slug_lower VARCHAR(180) GENERATED ALWAYS AS (LOWER(slug));

CREATE UNIQUE INDEX uq_projects_slug_lower ON projects (slug_lower);
