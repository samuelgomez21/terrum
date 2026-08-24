CREATE UNIQUE INDEX uq_users_email_lower ON users (LOWER(email));

CREATE UNIQUE INDEX uq_lots_project_code_lower ON lots (project_id, LOWER(code));

CREATE UNIQUE INDEX uq_projects_slug_lower ON projects (LOWER(slug));
