package com.example.raisetimeline.post;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.raisetimeline.auth.JwtService;
import com.example.raisetimeline.auth.SecurityConfig;

// PostController の「入口」だけを確かめる。Service は代役、DB も Docker も使わない。
// 入口のルール（SecurityConfig）と、札を読む部品（JwtService は代役）は、読み込む
@WebMvcTest(PostController.class)
@Import(SecurityConfig.class)
class PostControllerTests {

	private static final String TOKEN = "test-only-token";
	private static final long ALICE = 1L;

	@Autowired
	private MockMvc mockMvc;

	// Service は代役。呼ばれたかどうか・何を渡されたかを、あとで調べる
	@MockitoBean
	private PostService postService;

	// 札の中身を調べる部品も、代役。「この札は、alice（1 番）の札」という台本を渡す
	@MockitoBean
	private JwtService jwtService;

	@BeforeEach
	void setUp() {
		when(jwtService.parseUserId(TOKEN)).thenReturn(Optional.of(ALICE));
	}

	private static String bodyJson(String body) {
		return "{\"body\":\"" + body + "\"}";
	}

	// ログイン中として、送る（札を付ける）
	private static MockHttpServletRequestBuilder withLogin(MockHttpServletRequestBuilder request) {
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN);
	}

	// ---- ログインなしは入口で止める（401）。Service は、呼ばれない ----

	@Test
	void ログインなしの投稿は401でServiceを呼ばない() throws Exception {
		mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content(bodyJson("こんにちは")))
				.andExpect(status().isUnauthorized());

		verifyNoInteractions(postService);
	}

	@Test
	void ログインなしの編集と削除は401でServiceを呼ばない() throws Exception {
		mockMvc.perform(put("/api/posts/10").contentType(MediaType.APPLICATION_JSON).content(bodyJson("書き直し")))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(delete("/api/posts/10")).andExpect(status().isUnauthorized());

		verifyNoInteractions(postService);
	}

	// ---- 本文の長さ：入口（@Valid）で止める。Service は、呼ばれない ----

	@Test
	void 本文が空か空白だけなら400でServiceを呼ばない() throws Exception {
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON).content(bodyJson("")))
				.andExpect(status().isBadRequest());
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON).content(bodyJson("   ")))
				.andExpect(status().isBadRequest());

		verify(postService, never()).create(anyLong(), anyString(), any());
	}

	// 境目：280 文字までは通り、281 文字は止まる
	@Test
	void 本文は280文字までで281文字は400() throws Exception {
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON)
				.content(bodyJson("あ".repeat(280)))).andExpect(status().isCreated());
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON)
				.content(bodyJson("あ".repeat(281)))).andExpect(status().isBadRequest());

		// 通ったのは 280 文字の 1 回だけ
		verify(postService).create(eq(ALICE), eq("あ".repeat(280)), isNull());
		verify(postService, times(1)).create(anyLong(), anyString(), any());
	}

	@Test
	void 本文が1文字でも投稿できる() throws Exception {
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON).content(bodyJson("あ")))
				.andExpect(status().isCreated());
	}

	// ---- 受け渡し：Service に、何が渡されたか ----

	// 持ち主の id は、画面から送らせず、札から取り出す（なりすまし防止）
	@Test
	void 投稿では札の持ち主のidと本文がServiceに渡る() throws Exception {
		mockMvc.perform(withLogin(post("/api/posts")).contentType(MediaType.APPLICATION_JSON)
				.content(bodyJson("はじめての投稿"))).andExpect(status().isCreated());

		// 画像なしの投稿なので、3 つ目（画像）は null
		verify(postService).create(ALICE, "はじめての投稿", null);
	}

	@Test
	void 編集では持ち主のidと投稿のidと本文が渡る() throws Exception {
		mockMvc.perform(withLogin(put("/api/posts/10")).contentType(MediaType.APPLICATION_JSON)
				.content(bodyJson("書き直した本文"))).andExpect(status().isOk());

		verify(postService).update(ALICE, 10L, "書き直した本文");
	}

	@Test
	void 削除は204で持ち主のidと投稿のidが渡る() throws Exception {
		mockMvc.perform(withLogin(delete("/api/posts/10"))).andExpect(status().isNoContent());

		verify(postService).delete(ALICE, 10L);
	}

	// size を省略したら 20。ログインなしでも見られる（持ち主は null）
	@Test
	void 一覧のsizeを省略すると20でログインなしならnullが渡る() throws Exception {
		mockMvc.perform(get("/api/posts")).andExpect(status().isOk());

		verify(postService).list(isNull(), eq(20), isNull());
	}

	@Test
	void 一覧はログイン中なら持ち主のidが渡りsizeとbeforeもそのまま渡る() throws Exception {
		mockMvc.perform(withLogin(get("/api/posts")).param("before", "50").param("size", "5"))
				.andExpect(status().isOk());

		verify(postService).list(50L, 5, ALICE);
	}

}
