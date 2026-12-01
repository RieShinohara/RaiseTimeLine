# =============================================================
# 画像を入れる S3 のバケット（投稿の画像・アイコン画像）
#   公開するのは「中の画像を読むこと」だけ（IMG-1）。
#   一覧を見る・書き込む・削除するは、公開しない。
#   本物の写真や、個人情報が写った画像は、入れない（URL を知っていれば誰でも見られる）
# =============================================================

resource "aws_s3_bucket" "images" {
  # バケット名は、世界中で重ならない必要がある。先頭だけ決めて、後ろは自動で付ける
  bucket_prefix = "${var.project_name}-images-"

  # destroy のとき、中の画像ごと消す（消し残して、課金が続くのを防ぐ。消した画像は戻らない）
  force_destroy = true
}

# 公開を止める 4 つの「止め金」。
# 昔の方式の公開設定（ACL）は止めたまま、公開のルール（ポリシー）だけを使えるようにする
resource "aws_s3_bucket_public_access_block" "images" {
  bucket = aws_s3_bucket.images.id

  block_public_acls       = true
  ignore_public_acls      = true
  block_public_policy     = false
  restrict_public_buckets = false
}

# 公開のルール：誰でも（*）、バケットの中の物を 1 つずつ読める（s3:GetObject）
data "aws_iam_policy_document" "images_public_read" {
  statement {
    sid       = "PublicReadImages"
    effect    = "Allow"
    actions   = ["s3:GetObject"]
    resources = ["${aws_s3_bucket.images.arn}/*"]

    principals {
      type        = "*"
      identifiers = ["*"]
    }
  }
}

resource "aws_s3_bucket_policy" "images_public_read" {
  bucket = aws_s3_bucket.images.id
  policy = data.aws_iam_policy_document.images_public_read.json

  # 止め金を調整する前にルールを置くと断られるので、順番を指定する
  depends_on = [aws_s3_bucket_public_access_block.images]
}
