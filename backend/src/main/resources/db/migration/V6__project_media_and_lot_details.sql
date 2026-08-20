ALTER TABLE lots ADD COLUMN topography VARCHAR(80);
ALTER TABLE lots ADD COLUMN commercial_note VARCHAR(240);

ALTER TABLE project_documents DROP CONSTRAINT chk_project_documents_type;
ALTER TABLE project_documents ADD CONSTRAINT chk_project_documents_type CHECK (type IN ('COVER', 'GALLERY_IMAGE', 'PLAN'));
ALTER TABLE project_documents ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0;
ALTER TABLE project_documents ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW();

CREATE INDEX idx_project_documents_project_active_order ON project_documents (project_id, active, sort_order, id);
CREATE INDEX idx_project_documents_project_type_active ON project_documents (project_id, type, active);
