ALTER TABLE projects ADD COLUMN slug VARCHAR(180);
ALTER TABLE projects ADD COLUMN short_description VARCHAR(280);
ALTER TABLE projects ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE projects ADD COLUMN published BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE projects ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0;
ALTER TABLE projects ADD COLUMN main_image_url TEXT;
ALTER TABLE projects ADD COLUMN meta_title VARCHAR(180);
ALTER TABLE projects ADD COLUMN meta_description VARCHAR(300);

UPDATE projects
SET slug = 'project-' || id
WHERE slug IS NULL;

ALTER TABLE projects ALTER COLUMN slug SET NOT NULL;

CREATE UNIQUE INDEX uq_projects_slug ON projects (slug);
CREATE INDEX idx_projects_public_catalog ON projects (published, featured, status, sort_order);
