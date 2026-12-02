package com.example.raisetimeline.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.image.ImageStorage;
import com.jayway.jsonpath.JsonPath;

// アイコン画像の通しのテスト。S3 は代役（本物には触れない）。画像は、テストの中で作る（先頭の目印だけ本物）
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProfileIconApiTests {

	private static final String PASSWORD = "password1";
	private static final String URL_PREFIX = "https://images.example/";
	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3 };
	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0 };

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ImageStorage imageStorage;

	private String username;
	private String token;

	@BeforeEach
	void prepare() throws Exception {
		when(imageStorage.publicUrl(anyString())).thenAnswer(call -> URL_PREFIX + call.getArgument(0));
		username = "ic_" + suffix();
		token = loginAsNewUser(username);
	}

	private static String suffix() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
	}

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

	private ResultActions putIcon(String target, String bearerToken, byte[] data) throws Exception {
		var request = multipart(HttpMethod.PUT, "/api/users/" + target + "/icon").file(image(data));
		if (bearerToken != null) {
			request.header(HttpHeaders.AUTHORIZATION, bearer(bearerToken));
		}
		return mockMvc.perform(request);
	}

	// アイコンを設定して、保存された置き場所の名前を返す
	private String setIcon(byte[] data) throws Exception {
		String json = putIcon(username, token, data).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String url = JsonPath.read(json, "$.iconUrl");
		return url.replace(URL_PREFIX, "");
	}

	@Test
	void 設定するとプロフィールに出て_置き場所の名前は中身の種類で決まる() throws Exception {
		putIcon(username, token, JPEG).andExpect(status().isOk());

		ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
		verify(imageStorage).save(key.capture(), any(byte[].class), eq("image/jpeg"));
		assertThat(key.getValue()).matches("icons/[0-9a-f-]{36}\\.jpg");
		mockMvc.perform(get("/api/users/" + username))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.iconUrl").value(URL_PREFIX + key.getValue()));
	}

	@Test
	void 未設定のあいだは_iconUrlが_null() throws Exception {
		mockMvc.perform(get("/api/users/" + username))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.iconUrl").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void 投稿とコメントの投稿者にも_アイコンの_URLが出る() throws Exception {
		String key = setIcon(PNG);
		String postJson = mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
				.header(HttpHeaders.AUTHORIZATION, bearer(token)).content("{\"body\":\"こんにちは\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.author.iconUrl").value(URL_PREFIX + key))
				.andReturn().getResponse().getContentAsString();
		Number postId = JsonPath.read(postJson, "$.id");

		mockMvc.perform(get("/api/users/" + username + "/posts"))
				.andExpect(jsonPath("$.posts[0].author.iconUrl").value(URL_PREFIX + key));
		mockMvc.perform(post("/api/posts/" + postId + "/comments").contentType(MediaType.APPLICATION_JSON)
				.header(HttpHeaders.AUTHORIZATION, bearer(token)).content("{\"body\":\"コメント\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.author.iconUrl").value(URL_PREFIX + key));
		mockMvc.perform(get("/api/posts/" + postId + "/comments"))
				.andExpect(jsonPath("$.comments[0].author.iconUrl").value(URL_PREFIX + key));
	}

	@Test
	void 検索の結果にも_アイコンの_URLが出る() throws Exception {
		String key = setIcon(PNG);
		mockMvc.perform(get("/api/users").param("q", username))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.users[0].iconUrl").value(URL_PREFIX + key));
	}

	@Test
	void 差し替えると_新しい保存のあとで古い画像を消す() throws Exception {
		String oldKey = setIcon(PNG);

		String newKey = JsonPath.<String>read(
				putIcon(username, token, JPEG).andExpect(status().isOk())
						.andReturn().getResponse().getContentAsString(),
				"$.iconUrl").replace(URL_PREFIX, "");

		assertThat(newKey).isNotEqualTo(oldKey);
		verify(imageStorage).delete(oldKey);
		verify(imageStorage, never()).delete(newKey);
	}

	@Test
	void 差し替えの保存に失敗したら_古い画像は消さず_アイコンもそのまま() throws Exception {
		String oldKey = setIcon(PNG);
		doThrow(new RuntimeException("S3 に保存できない")).when(imageStorage)
				.save(anyString(), any(byte[].class), anyString());

		putIcon(username, token, JPEG).andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("画像を保存できませんでした"));

		verify(imageStorage, never()).delete(anyString());
		mockMvc.perform(get("/api/users/" + username))
				.andExpect(jsonPath("$.iconUrl").value(URL_PREFIX + oldKey));
	}

	@Test
	void 外すと_未設定に戻り_画像も消える() throws Exception {
		String key = setIcon(PNG);

		mockMvc.perform(delete("/api/users/" + username + "/icon").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.iconUrl").value(org.hamcrest.Matchers.nullValue()));

		verify(imageStorage).delete(key);
		mockMvc.perform(get("/api/users/" + username))
				.andExpect(jsonPath("$.iconUrl").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void 未設定のときに外しても_エラーにならない() throws Exception {
		mockMvc.perform(delete("/api/users/" + username + "/icon").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isOk());
		verify(imageStorage, never()).delete(anyString());
	}

	@Test
	void 他の人のアイコンは変えられず_外せず_画像も保存しない() throws Exception {
		String other = "ic_" + suffix();
		String otherToken = loginAsNewUser(other);

		putIcon(other, token, PNG).andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/users/" + other + "/icon").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isForbidden());

		verify(imageStorage, never()).save(anyString(), any(byte[].class), anyString());
		assertThat(otherToken).isNotBlank();
	}

	@Test
	void ログインなしは_401() throws Exception {
		putIcon(username, null, PNG).andExpect(status().isUnauthorized());
		mockMvc.perform(delete("/api/users/" + username + "/icon")).andExpect(status().isUnauthorized());
	}

	@Test
	void 種類が違う_空のファイルは_400で_保存しない() throws Exception {
		putIcon(username, token, "text".getBytes()).andExpect(status().isBadRequest());
		putIcon(username, token, new byte[0]).andExpect(status().isBadRequest());
		verify(imageStorage, never()).save(anyString(), any(byte[].class), anyString());
	}

	@Test
	void 五メガバイトちょうどは保存でき_超えると断る() throws Exception {
		// 本物のサーバーでは、上限を大きく超えると、手前で 413 になる（MockMvc には、その上限がない）
		putIcon(username, token, Arrays.copyOf(PNG, 5 * 1024 * 1024)).andExpect(status().isOk());
		putIcon(username, token, Arrays.copyOf(PNG, 5 * 1024 * 1024 + 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("画像は 5MB までです"));
		verify(imageStorage).save(anyString(), any(byte[].class), anyString());
	}

}
