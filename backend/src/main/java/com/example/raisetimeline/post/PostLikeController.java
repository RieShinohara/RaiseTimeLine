package com.example.raisetimeline.post;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.example.raisetimeline.post.PostDtos.LikeResponse;

// いいね。ログインが必要（SecurityConfig の「それ以外はログイン必須」）
@RestController
@RequestMapping("/api/posts/{id}/like")
@Tag(name = "いいね", description = "投稿にいいねをする・取り消す")
public class PostLikeController {

	private final PostLikeService postLikeService;

	public PostLikeController(PostLikeService postLikeService) {
		this.postLikeService = postLikeService;
	}

	@PutMapping
	public LikeResponse like(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
		return postLikeService.like(userId, id);
	}

	@DeleteMapping
	public LikeResponse unlike(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
		return postLikeService.unlike(userId, id);
	}

}
