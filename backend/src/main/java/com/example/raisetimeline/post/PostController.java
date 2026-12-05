package com.example.raisetimeline.post;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.raisetimeline.post.PostDtos.NewCountResponse;
import com.example.raisetimeline.post.PostDtos.PostImageForm;
import com.example.raisetimeline.post.PostDtos.PostPageResponse;
import com.example.raisetimeline.post.PostDtos.PostRequest;
import com.example.raisetimeline.post.PostDtos.PostResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

// @AuthenticationPrincipal Long userId は、アクセストークンの持ち主の ID。ログインしていなければ null
@RestController
@RequestMapping("/api/posts")
@Tag(name = "投稿", description = "投稿の一覧・詳細・作成・編集・削除（画像つきも）")
public class PostController {

	private final PostService postService;

	public PostController(PostService postService) {
		this.postService = postService;
	}

	// タイムライン（新しい順）。ログインなしで見られる（TL-3）
	@GetMapping
	// before：この投稿 id より古いものを返す（省略なら最新から）
	public PostPageResponse list(@RequestParam(required = false) Long before,
			@RequestParam(defaultValue = "20") int size, @AuthenticationPrincipal Long userId) {
		return postService.list(before, size, userId);
	}

	// after（投稿 id）より新しい投稿の件数（30 秒ごとの確認用）。投稿が 1 件もないときは、after=0
	@GetMapping("/new-count")
	public NewCountResponse newCount(@RequestParam long after, @AuthenticationPrincipal Long userId) {
		return postService.newCount(after, userId);
	}

	// 「フォロー中」のタイムライン：フォローしている人の投稿だけ。ログインが要る（TL-3）。
	// 「/{id}」より具体的なので、こちらが先に選ばれる。ログイン必須のルールは SecurityConfig（そちらも先に書く）
	@GetMapping("/following")
	public PostPageResponse listFollowing(@RequestParam(required = false) Long before,
			@RequestParam(defaultValue = "20") int size, @AuthenticationPrincipal Long userId) {
		return postService.listFollowing(userId, before, size);
	}

	// 「フォロー中」の新着の件数（30 秒ごとの確認用）。ログインが要る
	@GetMapping("/following/new-count")
	public NewCountResponse newCountFollowing(@RequestParam long after, @AuthenticationPrincipal Long userId) {
		return postService.newCountFollowing(userId, after);
	}

	// 投稿 1 件（詳細画面用）。ログインなしで見られる
	@GetMapping("/{id}")
	public PostResponse get(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
		return postService.get(id, userId);
	}

	// 画像のない投稿（JSON で送る）
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	// 同じ URL と方式は、仕様書では 1 つの項目にまとまる（見出しは、片方だけが残る）。だから、下の画像つきの方と、同じ見出しにする
	@Operation(summary = "投稿する（画像なしは JSON、画像つきは multipart/form-data）")
	public PostResponse create(@Valid @RequestBody PostRequest request, @AuthenticationPrincipal Long userId) {
		return postService.create(userId, request.body(), null);
	}

	// 画像つきの投稿（multipart/form-data で、body と image を送る。image は省略できる）。
	// URL と方式は上と同じで、送り方（Content-Type）で、どちらが受けるかが決まる
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	// 仕様書には、PostImageForm（body と image）の形を載せる。受け取りの動作は変わらない
	@Operation(summary = "投稿する（画像なしは JSON、画像つきは multipart/form-data）", requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE, schema = @Schema(implementation = PostImageForm.class))))
	public PostResponse createWithImage(@Valid @ModelAttribute PostRequest request,
			@RequestPart(name = "image", required = false) MultipartFile image, @AuthenticationPrincipal Long userId) {
		return postService.create(userId, request.body(), image);
	}

	@PutMapping("/{id}")
	public PostResponse update(@PathVariable Long id, @Valid @RequestBody PostRequest request,
			@AuthenticationPrincipal Long userId) {
		return postService.update(userId, id, request.body());
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
		postService.delete(userId, id);
	}

}
