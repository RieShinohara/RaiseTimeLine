package com.example.raisetimeline.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.example.raisetimeline.auth.ApiException;
import com.example.raisetimeline.comment.CommentMapper;
import com.example.raisetimeline.image.ImageStorage;
import com.example.raisetimeline.post.PostDtos.PostResponse;

// 投稿の編集・削除（PostService.update / delete）の「本人だけ」という判断を確かめる。DB も S3 も使わない。
// ユーザー 1 番（alice）が書いた投稿 10 番を、1 番本人と、2 番（bob）が触る、という場面
class PostServiceOwnerTests {

	private static final long ALICE = 1L;
	private static final long BOB = 2L;
	private static final long POST_ID = 10L;

	private PostMapper postMapper;
	private ImageStorage imageStorage;
	private PostService service;
	private Post post;

	// 準備：代役と、alice の投稿（画像つき）を用意する
	@BeforeEach
	void setUp() {
		postMapper = mock(PostMapper.class);
		imageStorage = mock(ImageStorage.class);
		service = new PostService(postMapper, mock(PostLikeMapper.class), mock(CommentMapper.class), imageStorage);

		post = new Post();
		post.setId(POST_ID);
		post.setUserId(ALICE);
		post.setBody("はじめての投稿");
		post.setImageKey("images/test-key.png");
		when(postMapper.findById(POST_ID)).thenReturn(post);
	}

	// ---- 削除 ----

	@Test
	void 他人の投稿は削除できず403で何も消さない() {
		ApiException e = catchThrowableOfType(ApiException.class, () -> service.delete(BOB, POST_ID));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
		// 結果が 403 でも、裏で消していたら意味がない。「呼ばれなかった」を確かめる
		verify(postMapper, never()).deleteById(anyLong(), anyLong());
		verify(imageStorage, never()).delete(anyString());
	}

	@Test
	void 存在しない投稿の削除は404() {
		when(postMapper.findById(99L)).thenReturn(null);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.delete(ALICE, 99L));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
		verify(postMapper, never()).deleteById(anyLong(), anyLong());
	}

	@Test
	void 本人なら投稿を削除して画像も消す() {
		when(postMapper.deleteById(POST_ID, ALICE)).thenReturn(1);

		service.delete(ALICE, POST_ID);

		verify(postMapper).deleteById(POST_ID, ALICE);
		verify(imageStorage).delete("images/test-key.png");
	}

	@Test
	void 画像のない投稿を削除しても画像の削除は呼ばない() {
		post.setImageKey(null);
		when(postMapper.deleteById(POST_ID, ALICE)).thenReturn(1);

		service.delete(ALICE, POST_ID);

		verify(imageStorage, never()).delete(anyString());
	}

	// 確認してから削除するまでの間に、ほかで消されていた場合。結果は同じ「消えている」ので、エラーにしない
	@Test
	void すでに消えていてもエラーにせず画像も消さない() {
		when(postMapper.deleteById(POST_ID, ALICE)).thenReturn(0);

		assertThatCode(() -> service.delete(ALICE, POST_ID)).doesNotThrowAnyException();

		verify(imageStorage, never()).delete(anyString());
	}

	// 画像が消せなくても、投稿の削除は成功として返す（利用者の操作は失敗にしない）
	@Test
	void 画像の削除に失敗しても削除は成功する() {
		when(postMapper.deleteById(POST_ID, ALICE)).thenReturn(1);
		doThrow(new RuntimeException("test-only failure")).when(imageStorage).delete("images/test-key.png");

		assertThatCode(() -> service.delete(ALICE, POST_ID)).doesNotThrowAnyException();
	}

	// ---- 編集 ----

	@Test
	void 他人の投稿は編集できず403で更新しない() {
		ApiException e = catchThrowableOfType(ApiException.class, () -> service.update(BOB, POST_ID, "のっとり"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
		verify(postMapper, never()).updateBody(anyLong(), anyLong(), anyString());
	}

	@Test
	void 存在しない投稿の編集は404() {
		when(postMapper.findById(99L)).thenReturn(null);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.update(ALICE, 99L, "新しい本文"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
		verify(postMapper, never()).updateBody(anyLong(), anyLong(), anyString());
	}

	@Test
	void 本文が同じなら更新しない() {
		PostResponse response = service.update(ALICE, POST_ID, "はじめての投稿");

		verify(postMapper, never()).updateBody(anyLong(), anyLong(), anyString());
		assertThat(response.body()).isEqualTo("はじめての投稿");
	}

	@Test
	void 本人が本文を変えると更新して返す() {
		when(postMapper.updateBody(POST_ID, ALICE, "書き直した本文")).thenReturn(1);
		Post updated = new Post();
		updated.setId(POST_ID);
		updated.setUserId(ALICE);
		updated.setBody("書き直した本文");
		// 1 回目の findById は元の投稿、2 回目（更新後の読み直し）は書き直した投稿を返す台本
		when(postMapper.findById(POST_ID)).thenReturn(post, updated);

		PostResponse response = service.update(ALICE, POST_ID, "書き直した本文");

		verify(postMapper).updateBody(POST_ID, ALICE, "書き直した本文");
		assertThat(response.body()).isEqualTo("書き直した本文");
	}

	// 確認のあとに投稿が消されると、更新が 0 件になる → 404
	@Test
	void 更新の途中で消されて0件なら404() {
		when(postMapper.updateBody(POST_ID, ALICE, "書き直した本文")).thenReturn(0);

		ApiException e = catchThrowableOfType(ApiException.class,
				() -> service.update(ALICE, POST_ID, "書き直した本文"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
	}

}
