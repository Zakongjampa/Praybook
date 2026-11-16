CREATE TABLE books (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255),
    description TEXT,
    language VARCHAR(64),
    cover_image_url VARCHAR(2048),
    source VARCHAR(1024),
    license VARCHAR(255),
    attribution TEXT,
    publication_status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT chk_books_publication_status CHECK (publication_status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_books_publication_status_title ON books (publication_status, title);

CREATE TABLE book_pages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    book_id BIGINT NOT NULL,
    page_number INT NOT NULL,
    content TEXT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_book_pages_book_page UNIQUE (book_id, page_number),
    CONSTRAINT chk_book_pages_page_number CHECK (page_number > 0),
    CONSTRAINT fk_book_pages_book FOREIGN KEY (book_id) REFERENCES books (id) ON DELETE CASCADE
);

CREATE TABLE bookmarks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    book_page_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_bookmarks_user_page UNIQUE (user_id, book_page_id),
    CONSTRAINT fk_bookmarks_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_bookmarks_book_page FOREIGN KEY (book_page_id) REFERENCES book_pages (id) ON DELETE CASCADE
);

CREATE INDEX idx_bookmarks_user_created ON bookmarks (user_id, created_at);
