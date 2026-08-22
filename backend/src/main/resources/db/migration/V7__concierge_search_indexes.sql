CREATE INDEX idx_lots_status_area ON lots (status, area_square_meters);
CREATE INDEX idx_lots_status_price ON lots (status, price);
CREATE INDEX idx_lots_project_status ON lots (project_id, status);
CREATE INDEX idx_projects_published_location ON projects (published, location);
