ALTER TABLE tsoks
    ADD COLUMN type VARCHAR(16) NOT NULL DEFAULT 'PRAYER';

ALTER TABLE tsoks
    ADD CONSTRAINT chk_tsoks_type CHECK (type IN ('PRAYER', 'BOOK'));

ALTER TABLE tsok_entries
    MODIFY COLUMN prayer_id BIGINT NULL;

ALTER TABLE tsok_entries
    ADD COLUMN book_id BIGINT NULL;

ALTER TABLE tsok_entries
    ADD CONSTRAINT fk_tsok_entries_book FOREIGN KEY (book_id) REFERENCES books (id);

ALTER TABLE tsok_entries
    ADD CONSTRAINT chk_tsok_entry_target CHECK (
        (prayer_id IS NOT NULL AND book_id IS NULL)
        OR (prayer_id IS NULL AND book_id IS NOT NULL)
    );

CREATE INDEX idx_tsok_entry_book ON tsok_entries (book_id);
