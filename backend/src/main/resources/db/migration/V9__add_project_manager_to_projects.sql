ALTER TABLE projects
    ADD COLUMN project_manager_id BIGINT;

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_project_manager
        FOREIGN KEY (project_manager_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX idx_projects_project_manager_id ON projects (project_manager_id);
