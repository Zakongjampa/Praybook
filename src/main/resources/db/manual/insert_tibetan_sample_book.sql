-- Optional UTF-8 sample data for MySQL. Run this manually; it is not a Flyway migration.
SET NAMES utf8mb4;

START TRANSACTION;

INSERT INTO books (
    title,
    author,
    description,
    language,
    source,
    license,
    attribution,
    publication_status
) VALUES (
    'ཞི་བདེའི་སྨོན་ལམ།',
    'Praybook sample',
    'ཞི་བདེ་དང་བྱམས་སེམས་སྒོམ་པའི་དཔེ་མཚོན་དཔེ་དེབ།',
    'bo',
    'Original sample text created for Praybook',
    'Sample text',
    'Original Tibetan-language sample for database testing; not a canonical or traditional liturgical text.',
    'PUBLISHED'
);

SET @tibetan_sample_book_id = LAST_INSERT_ID();

INSERT INTO book_pages (book_id, page_number, content) VALUES
(
    @tibetan_sample_book_id,
    1,
    '## ཞི་བདེའི་སྨོན་ལམ།

སེམས་ཅན་ཐམས་ཅད་བདེ་བ་དང་ལྡན་པར་ཤོག།

ཉིན་རེ་བཞིན་བྱམས་སེམས་དང་བཟོད་པ་སྤེལ་བར་ཤོག།'
),
(
    @tibetan_sample_book_id,
    2,
    '## དབུགས་ལ་དྲན་པ།

དབུགས་འབྱིན་འཇུག་ལ་དལ་བུས་དྲན་པ་བཞག།

སེམས་འཕྲོ་ན་ཞི་བུས་ད་ལྟར་ལོག་ཤོག།'
),
(
    @tibetan_sample_book_id,
    3,
    '## བྱམས་སེམས།

རང་གི་སེམས་ལ་བྱམས་པ་སྐྱེ་བར་ཤོག།

གཞན་གྱི་སེམས་ལ་བདེ་བ་འཕེལ་བར་ཤོག།'
),
(
    @tibetan_sample_book_id,
    4,
    '## བཟོད་པ།

དཀའ་ངལ་འཕྲད་ཚེ་སེམས་ཞི་བར་གནས་པར་ཤོག།

གཞན་ལ་གུས་པ་དང་བཟོད་པས་སྤྱོད་པར་ཤོག།'
),
(
    @tibetan_sample_book_id,
    5,
    '## ཉིན་མོའི་མཇུག་སྨོན།

དེ་རིང་བསགས་པའི་དགེ་བ་ཀུན།

སེམས་ཅན་ཐམས་ཅད་ཀྱི་བདེ་བར་བསྔོ།

མི་རྟག་པ་དྲན་ནས་སང་ཉིན་ཡང་དགེ་བའི་ལས་ལ་འབད་པར་ཤོག།'
);

COMMIT;
