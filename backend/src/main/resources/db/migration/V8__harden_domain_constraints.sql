ALTER TABLE leads
    ADD CONSTRAINT chk_leads_source CHECK (source IN ('WEB', 'CONCIERGE'));

ALTER TABLE projects
    ADD CONSTRAINT chk_projects_starting_price_positive CHECK (starting_price > 0);

ALTER TABLE lots
    ADD CONSTRAINT chk_lots_price_positive CHECK (price > 0);

ALTER TABLE lots
    ADD CONSTRAINT chk_lots_area_square_meters_positive CHECK (area_square_meters > 0);

ALTER TABLE projects
    ADD CONSTRAINT chk_projects_sort_order_non_negative CHECK (sort_order >= 0);

ALTER TABLE project_documents
    ADD CONSTRAINT chk_project_documents_sort_order_non_negative CHECK (sort_order >= 0);

ALTER TABLE project_documents
    ADD CONSTRAINT chk_project_documents_size_bytes_non_negative CHECK (size_bytes IS NULL OR size_bytes >= 0);
