-- Run in the SJSUClassrooms database after scripts 001–007.
-- Existing duplicate names or room numbers within a building must be reconciled first.
-- For an existing database, run CreateTables with --administration-only.
-- That mode skips applied changes and does not seed or rewrite existing locations.
ALTER TABLE Building ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE Classrooms ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE Building ADD CONSTRAINT uq_building_name UNIQUE (building_name);
ALTER TABLE Classrooms ADD CONSTRAINT uq_classroom_number UNIQUE (buildingId, classroom_num);
ALTER TABLE Reviews ADD COLUMN removed_at DATETIME NULL;
ALTER TABLE Reports MODIFY COLUMN reportId INT NOT NULL AUTO_INCREMENT;
ALTER TABLE Reports ADD COLUMN classroomReviewId INT NULL;
ALTER TABLE Reports ADD CONSTRAINT fk_reports_classroom_review
    FOREIGN KEY (classroomReviewId) REFERENCES ClassroomReviews(reviewID);
ALTER TABLE Reports ADD CONSTRAINT chk_report_one_target
    CHECK ((classroomId IS NOT NULL) + (buildingId IS NOT NULL) + (classroomReviewId IS NOT NULL) = 1);
ALTER TABLE Reports DROP CHECK chk_report_target;
