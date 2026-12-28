-- Existing production databases can have a prayer.number primary key without
-- AUTO_INCREMENT. Hibernate omits the generated ID on inserts, so align it
-- with the entity mapping and the baseline schema.
ALTER TABLE prayer
    MODIFY COLUMN number BIGINT NOT NULL AUTO_INCREMENT;
