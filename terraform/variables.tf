# =============================================================
# 変数（あとで変えるかもしれない値に、名前を付けたもの）
#   秘密の値は、ここに書かない（このファイルは、公開される）
# =============================================================

variable "aws_region" {
  description = "AWS の地域（リージョン）。東京"
  type        = string
  default     = "ap-northeast-1"
}

variable "project_name" {
  description = "このアプリの名前。タグと、バケット名の先頭に使う（英小文字）"
  type        = string
  default     = "raisetimeline"
}
