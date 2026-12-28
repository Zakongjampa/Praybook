-- Existing production databases can have a prayer.number primary key without
-- AUTO_INCREMENT. The column's type and values stay the same; MySQL otherwise
-- blocks this change because other tables reference prayer.number.
SET FOREIGN_KEY_CHECKS = 0;

ALTER TABLE prayer
    MODIFY COLUMN number BIGINT NOT NULL AUTO_INCREMENT;

SET FOREIGN_KEY_CHECKS = 1;
