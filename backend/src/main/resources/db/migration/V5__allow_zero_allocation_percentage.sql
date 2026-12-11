ALTER TABLE allocations
    DROP CONSTRAINT IF EXISTS chk_allocations_percentage;

ALTER TABLE allocations
    ADD CONSTRAINT chk_allocations_percentage
    CHECK (allocation_percentage BETWEEN 0 AND 100);
