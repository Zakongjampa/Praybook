-- Existing production databases can have a users.id primary key without
-- AUTO_INCREMENT. Preserve current IDs while enabling generated user IDs.
SET FOREIGN_KEY_CHECKS = 0;

ALTER TABLE users
    MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT;

SET FOREIGN_KEY_CHECKS = 1;
