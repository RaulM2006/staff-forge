CREATE TABLE project_position_skills (
    position_id BIGINT NOT NULL,
    skill_id    BIGINT NOT NULL,
    PRIMARY KEY (position_id, skill_id),
    CONSTRAINT fk_position_skills_position
        FOREIGN KEY (position_id) REFERENCES project_positions (id) ON DELETE CASCADE,
    CONSTRAINT fk_position_skills_skill
        FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE CASCADE
);

CREATE INDEX idx_position_skills_position_id ON project_position_skills (position_id);
CREATE INDEX idx_position_skills_skill_id    ON project_position_skills (skill_id);
