-- Administrative flags and moderation reports. Existing accounts remain regular users.
ALTER TABLE Users ADD COLUMN IF NOT EXISTS Is_Admin BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE Users ADD COLUMN IF NOT EXISTS Is_Suspended BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS Reports (
    Report_Id BIGINT PRIMARY KEY AUTO_INCREMENT,
    Review_Id INT NOT NULL,
    Reporter_UserId CHAR(9) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    Reason VARCHAR(500) NOT NULL,
    Status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    Created_At DATETIME NOT NULL,
    Resolved_By CHAR(9) CHARACTER SET ascii COLLATE ascii_bin NULL,
    Resolved_At DATETIME NULL,
    FOREIGN KEY (Review_Id) REFERENCES Reviews(Review_Id),
    FOREIGN KEY (Reporter_UserId) REFERENCES Users(UserId),
    FOREIGN KEY (Resolved_By) REFERENCES Users(UserId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
