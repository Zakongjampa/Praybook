CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255),
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    hashed_password VARCHAR(255),
    email VARCHAR(255),
    is_admin BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE prayer (
    number BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    content TEXT,
    PRIMARY KEY (number)
);

CREATE TABLE refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    revoked BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_refresh_token_user ON refresh_tokens (user_id);

CREATE TABLE like_prayer (
    like_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    prayer_id BIGINT NOT NULL,
    liked_at TIMESTAMP(6),
    PRIMARY KEY (like_id),
    CONSTRAINT uk_like_prayer_prayer_user UNIQUE (prayer_id, user_id),
    CONSTRAINT fk_like_prayer_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_like_prayer_prayer FOREIGN KEY (prayer_id) REFERENCES prayer (number)
);
CREATE INDEX idx_like_prayer_user ON like_prayer (user_id);

CREATE TABLE tsoks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    share_token_hash VARCHAR(255),
    manage_token_hash VARCHAR(255),
    owner_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_tsoks_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

CREATE UNIQUE INDEX idx_tsok_share_token_hash ON tsoks (share_token_hash);
CREATE UNIQUE INDEX idx_tsok_manage_token_hash ON tsoks (manage_token_hash);

CREATE TABLE tsok_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tsok_id BIGINT NOT NULL,
    prayer_id BIGINT NOT NULL,
    position INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_tsok_entry_position UNIQUE (tsok_id, position),
    CONSTRAINT fk_tsok_entries_tsok FOREIGN KEY (tsok_id) REFERENCES tsoks (id),
    CONSTRAINT fk_tsok_entries_prayer FOREIGN KEY (prayer_id) REFERENCES prayer (number)
);
CREATE INDEX idx_tsok_entry_tsok_position ON tsok_entries (tsok_id, position);

CREATE TABLE tsok_participants (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tsok_id BIGINT NOT NULL,
    token_hash VARCHAR(255),
    position INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tsok_participants_tsok FOREIGN KEY (tsok_id) REFERENCES tsoks (id)
);
CREATE UNIQUE INDEX idx_tsok_participant_token_hash ON tsok_participants (token_hash);

CREATE TABLE tsok_likes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    prayer_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_tsok_like_participant_prayer UNIQUE (participant_id, prayer_id),
    CONSTRAINT fk_tsok_likes_participant FOREIGN KEY (participant_id) REFERENCES tsok_participants (id),
    CONSTRAINT fk_tsok_likes_prayer FOREIGN KEY (prayer_id) REFERENCES prayer (number)
);
