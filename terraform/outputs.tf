# =============================================================
# 作ったあとに取り出す値（アプリの .env に書くために使う）
#   値は、チャットやリポジトリに貼らない
# =============================================================

output "image_bucket_name" {
  description = "画像を入れる S3 のバケット名"
  value       = aws_s3_bucket.images.bucket
}

output "image_bucket_region" {
  description = "バケットのある地域"
  value       = var.aws_region
}
