ALTER TABLE "user" ALTER COLUMN email DROP NOT NULL;

ALTER TABLE "user" ADD COLUMN username VARCHAR(255);

UPDATE "user" SET username = full_name WHERE username IS NULL;

CREATE UNIQUE INDEX uk_user_phone ON "user" (phone);