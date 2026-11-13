-- first_name and last_name identify people, not accounts, so they must not be unique.
ALTER TABLE users DROP INDEX first_name;
ALTER TABLE users DROP INDEX last_name;
