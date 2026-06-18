-- Add attachments column to tasks table if not exists
-- This script runs on application startup

SET @column_exists = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'tasks'
    AND COLUMN_NAME = 'attachments'
);

SET @sql = IF(@column_exists = 0,
    'ALTER TABLE tasks ADD COLUMN attachments JSON NULL',
    'SELECT ''Column attachments already exists'' AS message'
);

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

