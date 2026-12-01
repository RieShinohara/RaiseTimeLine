-- 投稿の画像（docs/features/03-image.md）。画像の本体は S3 に置き、ここには「置き場所の名前（キー）」だけを持つ。
-- 画像のない投稿は、空（NULL）。1 投稿に 1 枚（IMG-2）なので、列を 1 つ足す
ALTER TABLE posts ADD COLUMN image_key VARCHAR(255);
