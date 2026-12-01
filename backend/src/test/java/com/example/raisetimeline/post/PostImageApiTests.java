package com.example.raisetimeline.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.image.ImageStorage;
import com.jayway.jsonpath.JsonPath;

// 画像つきの投稿の通しのテスト。S3 は代役（本物には触れない）。画像は、テストの中で作る（先頭の目印だけ本物）
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PostImageApiTests {

	private static final String PASSWORD = "password1";
	private static final int FIVE_MB = 5 * 1024 * 1024;
	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3 };

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ImageStorage imageStorage;

	private String username;
	private String token;

	@BeforeEach
	void prepare() throws Exception {
		when(imageStorage.publicUrl(anyString()))
				.thenAnswer(call -> "https://images.example/" + call.getArgument(0));
		username = "i_" + suffix();
		token = loginAsNewUser(username);
	}

	private static String suffix() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
	}

	// 登録してログインし、アクセストークンを返す
	private String loginAsNewUser(String name) throws Exception {
		String email = name + "@example.com";
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"password\":\"%s\",\"username\":\"%s\",\"displayName\":\"テスト\"}"
						.formatted(email, PASSWORD, name)))
				.andExpect(status().isCreated());
		MvcResult login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
				.andExpect(status().isOk())
				.andReturn();
		return JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
	}

	private static String bearer(String value) {
		return "Bearer " + value;
	}

	// ファイル名と、申告する種類は、わざと固定する（中身で見分けることを確かめるため）
	private static MockMultipartFile image(byte[] data) {
		return new MockMultipartFile("image", "sample.png", "image/png", data);
	}

	private ResultActions postImage(String body, byte[] data) throws Exception {
		return mockMvc.perform(multipart("/api/posts").file(image(data)).param("body", body)
				.header(HttpHeaders.AUTHORIZATION, bearer(token)));
	}

	// 画像つきで投稿して、投稿の id と、保存された置き場所の名前を返す
	private Saved createWithImage() throws Exception {
		String json = postImage("画像つき", PNG).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		Number id = JsonPath.read(json, "$.id");
		String url = JsonPath.read(json, "$.imageUrl");
		return new Saved(id.longValue(), url.replace("https://images.example/", ""));
	}

	private record Saved(long id, String key) {
	}

	private void assertNoPostCreated() throws Exception {
		mockMvc.perform(get("/api/users/" + username + "/posts"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.posts").isEmpty());
	}

	@Test
	void 四つの種類は中身で見分けて保存し一覧にもURLが出る() throws Exception {
		byte[][] samples = {
				{ (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0 },
				PNG,
				"GIF89a....".getBytes(StandardCharsets.US_ASCII),
				"RIFF0000WEBP....".getBytes(StandardCharsets.US_ASCII) };
		String[] extensions = { "jpg", "png", "gif", "webp" };
		String[] types = { "image/jpeg", "image/png", "image/gif", "image/webp" };
		for (int i = 0; i < samples.length; i++) {
			String json = postImage("画像 " + i, samples[i]).andExpect(status().isCreated())
					.andReturn().getResponse().getContentAsString();
			ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
			ArgumentCaptor<byte[]> data = ArgumentCaptor.forClass(byte[].class);
			verify(imageStorage).save(key.capture(), data.capture(), org.mockito.ArgumentMatchers.eq(types[i]));
			assertThat(key.getValue()).matches("posts/[0-9a-f-]{36}\\." + extensions[i]);
			assertThat(data.getValue()).isEqualTo(samples[i]);
			String url = JsonPath.read(json, "$.imageUrl");
			assertThat(url).isEqualTo("https://images.example/" + key.getValue());
		}
		mockMvc.perform(get("/api/users/" + username + "/posts"))
				.andExpect(jsonPath("$.posts[0].imageUrl").value(org.hamcrest.Matchers.endsWith(".webp")))
				.andExpect(jsonPath("$.posts[3].imageUrl").value(org.hamcrest.Matchers.endsWith(".jpg")));
	}

	@Test
	void 画像でないファイルは名前がpngでも断る() throws Exception {
		postImage("だめ", "<html>text</html>".getBytes(StandardCharsets.US_ASCII))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("画像は JPEG・PNG・GIF・WebP にしてください"));
		postImage("空", new byte[0]).andExpect(status().isBadRequest());
		verify(imageStorage, never()).save(anyString(), any(), anyString());
		assertNoPostCreated();
	}

	@Test
	void 五メガバイトちょうどは保存でき超えると断る() throws Exception {
		postImage("ちょうど", Arrays.copyOf(PNG, FIVE_MB)).andExpect(status().isCreated());
		postImage("超える", Arrays.copyOf(PNG, FIVE_MB + 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("画像は 5MB までです"));
		verify(imageStorage).save(anyString(), any(), anyString());
	}

	@Test
	void 画像を保存できなければ投稿は作らない() throws Exception {
		doThrow(new IllegalStateException("テスト用の失敗")).when(imageStorage).save(anyString(), any(), anyString());
		postImage("失敗する", PNG)
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("画像を保存できませんでした"));
		assertNoPostCreated();
	}

	@Test
	void 本文は画像があっても必須で断るときは画像を保存しない() throws Exception {
		postImage("  ", PNG).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("本文を入力してください"));
		mockMvc.perform(multipart("/api/posts").file(image(PNG)).header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isBadRequest());
		verify(imageStorage, never()).save(anyString(), any(), anyString());
	}

	@Test
	void ブラウザの改行は一文字に数える() throws Exception {
		// 279 文字 ＋ 改行 1 つ ＝ 280 文字。CR+LF のまま数えると 281 文字になる
		mockMvc.perform(multipart("/api/posts").param("body", "あ".repeat(139) + "\r\n" + "い".repeat(140))
				.header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.body").value("あ".repeat(139) + "\n" + "い".repeat(140)))
				.andExpect(jsonPath("$.imageUrl").doesNotExist());
		verify(imageStorage, never()).save(anyString(), any(), anyString());
	}

	@Test
	void ログインしていないと画像つきの投稿はできない() throws Exception {
		mockMvc.perform(multipart("/api/posts").file(image(PNG)).param("body", "x"))
				.andExpect(status().isUnauthorized());
		verify(imageStorage, never()).save(anyString(), any(), anyString());
	}

	@Test
	void 本文を編集しても画像は残る() throws Exception {
		Saved saved = createWithImage();
		mockMvc.perform(put("/api/posts/" + saved.id()).header(HttpHeaders.AUTHORIZATION, bearer(token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"直した\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.imageUrl").value("https://images.example/" + saved.key()));
		verify(imageStorage, never()).delete(anyString());
	}

	@Test
	void 投稿を削除すると画像も削除する() throws Exception {
		Saved saved = createWithImage();
		mockMvc.perform(delete("/api/posts/" + saved.id()).header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isNoContent());
		verify(imageStorage).delete(saved.key());
	}

	@Test
	void 画像の削除に失敗しても投稿は削除される() throws Exception {
		Saved saved = createWithImage();
		doThrow(new IllegalStateException("テスト用の失敗")).when(imageStorage).delete(anyString());
		mockMvc.perform(delete("/api/posts/" + saved.id()).header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/posts/" + saved.id())).andExpect(status().isNotFound());
	}

	@Test
	void 他の人は削除できず画像も残る() throws Exception {
		Saved saved = createWithImage();
		String other = loginAsNewUser("o_" + suffix());
		mockMvc.perform(delete("/api/posts/" + saved.id()).header(HttpHeaders.AUTHORIZATION, bearer(other)))
				.andExpect(status().isForbidden());
		verify(imageStorage, never()).delete(anyString());
	}

}
