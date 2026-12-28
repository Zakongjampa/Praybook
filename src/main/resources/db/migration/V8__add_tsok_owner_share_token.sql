ALTER TABLE tsoks
    ADD COLUMN owner_share_token VARCHAR(64);

CREATE UNIQUE INDEX idx_tsok_owner_share_token ON tsoks (owner_share_token);
