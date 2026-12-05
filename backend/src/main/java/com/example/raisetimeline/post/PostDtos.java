package com.example.raisetimeline.post;

import java.time.Instant;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 投稿 API の、入力と出力の形（docs/features/02-post.md、04-timeline.md）
public final class PostDtos {

	private PostDtos() {
	}

	// 投稿・編集の入力。空は不可、280 文字まで。本文の前後の空白は、取ってから検査・保存する（B9）。
	// 検査（@NotBlank・@Size）は、このコンストラクタのあとに行われるので、取った後の文字数で数える
	public record PostRequest(
			@NotBlank(message = "本文を入力してください")
			@Size(max = 280, message = "本文は 280 文字までです")
			String body) {

		public PostRequest {
			// 画像つきの投稿（multipart）では、ブラウザが改行を CR+LF（2 文字）で送るので、LF（1 文字）にそろえる。
			// strip() は、全角の空白も取る（trim() は、半角の空白と制御文字だけ）
			body = body == null ? null : body.replace("\r\n", "\n").strip();
		}

	}

	// 画像つき投稿の送り方（multipart/form-data）。仕様書（Swagger）に、body と image の両方を載せるための、説明だけの形。
	// 実際の受け取りは PostController.createWithImage（body と image を、別々の引数で受ける）。
	// これがないと、仕様書に body しか出ない（image が抜ける）
	public record PostImageForm(
			@Schema(description = "本文（280 文字まで）", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 280)
			String body,
			@Schema(description = "画像（省略できる。5MB まで。JPEG・PNG・GIF・WebP）", type = "string", format = "binary")
			MultipartFile image) {
	}

	// 投稿者。メールアドレスは、他の人に見せない（入れない）。iconUrl：アイコン画像の URL（未設定なら null）
	public record AuthorResponse(Long id, String username, String displayName, String iconUrl) {
	}

	// updatedAt が空でなければ、「編集済み」（POST-1）。
	// likeCount：いいねの数。likedByMe：ログイン中の自分が押したか（ログインなしは、常に false）。
	// commentCount：コメントの数（返信を含む合計）。imageUrl：画像の URL（画像がなければ null）
	public record PostResponse(Long id, String body, Instant createdAt, Instant updatedAt, AuthorResponse author,
			long likeCount, boolean likedByMe, long commentCount, String imageUrl) {

		static PostResponse from(Post post, String imageUrl, String authorIconUrl, long likeCount, boolean likedByMe,
				long commentCount) {
			return new PostResponse(post.getId(), post.getBody(), post.getCreatedAt(), post.getUpdatedAt(),
					new AuthorResponse(post.getUserId(), post.getUsername(), post.getDisplayName(), authorIconUrl),
					likeCount, likedByMe, commentCount, imageUrl);
		}

	}

	// hasNext：このあとにも、続き（もっと古い投稿）があるか（無限スクロールで、読み込みを続けるかの判断）
	public record PostPageResponse(List<PostResponse> posts, boolean hasNext) {
	}

	public record NewCountResponse(long count) {
	}

	// いいねを押した・取り消したあとの、その投稿の数と、自分が押した状態
	public record LikeResponse(long likeCount, boolean liked) {
	}

}
