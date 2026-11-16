# Plan: Books, Pages, and Bookmarks
# Plan: Prayer Content Storage and Consistent Reading Format

## Problem and proposed approach

Add a multi-book reading feature to Praybook where each book contains many
individually addressable pages, readers can fetch a particular page, and signed-in
users can bookmark pages across books. Follow the existing Spring MVC, service,
repository, JPA, and JWT patterns. Store book metadata and page text in normalized
relational tables, with one page per row and stable page numbers. Keep bookmarks
user-scoped and separate from any future reading-position feature.
Determine whether prayer text should remain Markdown or move to another storage
format, and establish a repeatable way to author and display it. Keep the
canonical prayer content portable and independent of UI styling. The current
backend stores `Prayer.content` as a string in a SQL `TEXT` column, accepts and
returns it as a string in `PrayerDTO`, and this repository does not contain the
React frontend.

## Recommended architecture
## Recommendation

- **Book**: catalog metadata such as title, author, description, language,
  cover-image URL, publication/source/license metadata, and publication status.
- **BookPage**: one row per page, with a foreign key to Book, a positive page
  number, and the page's text/content. Add a unique constraint on
  `(book_id, page_number)` and an index for sequential page access. Public page
  addressing should use `(bookId, pageNumber)` rather than database row IDs.
- **Bookmark**: one row per user and page, with foreign keys to both User and
  BookPage, a creation timestamp, and a unique constraint on
  `(user_id, book_page_id)`. Derive the book relationship through the page unless
  query performance later justifies storing a redundant, consistently enforced
  `book_id`.
- **Ownership/security**: books form a shared catalog curated by an admin or
  trusted import process. Published books and pages can be read without login;
  bookmark list/create/delete require login. Derive the user from the JWT
  principal—never accept a user ID in bookmark routes. Do not expose unpublished
  books publicly.
- **API boundaries**: keep `books` and `bookmarks` as separate feature packages.
  Use DTOs, not entities. Paginate catalog/search/bookmark-list operations.
  Fetch a page by book ID and page number; include previous/next metadata or a
  paged page-list route for reader navigation. Return 404 for missing books or
  pages.
- **Reading experience**: fetch pages on demand. A client may cache a small
  reading window for travel/offline use; defer server-side offline sync until
  client storage and conflict requirements are known. If books include scans or
  other large assets, keep those in object storage and store references/metadata
  in the database, not binary blobs.
- **Copyright/content**: ingest only books Praybook owns, has permission to
  distribute, or that are public domain under applicable law. Preserve source,
  license, and attribution metadata.
- Keep Markdown as the canonical stored format for prayer content. It is
  readable in the database/API, portable, easy to version or import, and
  supports the text structures likely needed for prayers without tying content
  to one editor or UI framework.
- Define a small supported Markdown style guide (headings, paragraphs, line
  breaks, emphasis, lists, and block quotes as actually needed). Use a canonical
  example/template and validate representative existing prayers against it.
- Put typography and layout in the reader UI (CSS/design system), not in stored
  inline styles or custom HTML. This keeps all prayers visually consistent and
  lets the design change without rewriting content.
- In the React app, use one shared Markdown renderer for prayer detail and any
  previews. If authors need a visual editor, use a Markdown editor with live
  preview rather than storing editor-specific rich-text JSON. A WYSIWYG editor
  is an alternative only if nontechnical contributors need it; select one that
  can import/export the chosen Markdown subset without silently losing content.
- Treat Markdown as untrusted input at render time: disable raw HTML by default
  and sanitize generated HTML if rendering plugins that can emit HTML are used.
  Avoid executable embeds and arbitrary styles.
- Keep plain text for content that never needs semantic formatting. Consider a
  structured block format only if requirements grow to include non-text media,
  synchronized translations, annotations, or independently styled segments;
  those needs are not currently evident.

## Todos

1. Define and document the books/pages/bookmarks API contract, visibility,
   content format, and import/legal constraints.
2. Add Book, BookPage, and Bookmark persistence with constraints/indexes and a
   production-safe schema migration.
3. Implement public catalog/page read APIs and admin-only book publication/import
   management.
4. Implement authenticated, current-user-only bookmark create/list/delete APIs.
5. Add integration tests for page ordering/not-found behavior, published
   visibility, bookmark isolation, and database constraints.
6. Document endpoints and example payloads in README/OpenAPI; verify build and
   full test suite.
1. Confirm where the React frontend lives and inspect its current prayer detail,
   admin editing, and Markdown rendering behavior.
2. Define a narrow Markdown content contract and provide a representative prayer
   template, including paragraph and line-break conventions.
3. Choose and integrate one shared frontend renderer and (if needed) an admin
   Markdown editor with preview; define a typography theme for consistent output.
4. Ensure safe rendering defaults and verify layout for mobile, long prayers,
   lists/quotes, and multilingual text.
5. Confirm the database column supports expected maximum content size and add
   tests or migration only if required by the content contract.
6. Document authoring conventions and verify representative prayer content
   renders consistently without changing the meaning of existing content.

## Notes and decisions

- This plan assumes a shared catalog curated by administrators; users bookmark
  pages but do not upload books.
- Start with plain text or safely rendered content in page rows; do not accept
  arbitrary executable HTML.
- The project currently uses Hibernate `ddl-auto=update` in production and has
  no configured migration tool. Prefer Flyway for production changes, after
  reviewing existing MySQL schemas and deciding baseline/migration ownership.
- Keep personal reading position separate from explicit bookmarks. Add a
  `ReadingProgress` record only if automatic “continue reading” is requested.
- Before implementation, confirm whether catalog/page reads should be public or
  login-only, who may add books, and whether pages are plain text, rich text, or
  scans. Proposed defaults favor public reading and admin-curated content.
- Markdown is a good fit for the current text-only use case; storing raw HTML,
  presentation-specific markup, or editor JSON would add coupling without a
  demonstrated benefit.
- A React Markdown component/library affects display, not persistence. The
  desired visual result should primarily come from shared CSS and typography.
- No React package manifest or frontend source appeared in this repository tree,
  so frontend package selection and implementation require locating the separate
  frontend project before execution.
- This is a plan only; no project code has been changed. Implementation should
  start only after explicit approval.
  start only after explicit approval and locating the frontend repository.

