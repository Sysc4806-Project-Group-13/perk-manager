-- Records which user posted each perk.
-- Nullable: perks added by earlier migrations have no author.
ALTER TABLE perks
    ADD COLUMN created_by BIGINT;

-- If a user is ever deleted, their perks stay and simply lose their author
ALTER TABLE perks
    ADD CONSTRAINT fk_perks_created_by
        FOREIGN KEY (created_by)
            REFERENCES users(id)
            ON DELETE SET NULL;

-- Allows efficient lookup of the perks posted by a user
CREATE INDEX idx_perks_created_by
    ON perks(created_by);