package com.example.raisetimeline.openapi;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.raisetimeline.TestcontainersConfiguration;

// SWAGGER_ENABLED=true のとき、API 仕様書が、ログインなしで返る。中身（画像の欄・JWT の札・見出し）も確かめる。
// .env は読まない（手元の設定に左右されないように）
@SpringBootTest(properties = { "spring.config.import=optional:file:./no-such-file.properties", "SWAGGER_ENABLED=true" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SwaggerOpenApiTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 有効にすると仕様書がログインなしで返る() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").value(startsWith("3.")))
				.andExpect(jsonPath("$.paths['/api/posts']").exists())
				.andExpect(jsonPath("$.paths['/api/auth/login']").exists());
	}

	@Test
	void 画像つき投稿の仕様に画像の欄がある() throws Exception {
		// 画像の欄が抜けていたのを直した（PostDtos.PostImageForm）。直した内容が、また抜けないように見張る
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(jsonPath("$.paths['/api/posts'].post.requestBody.content['multipart/form-data']").exists())
				.andExpect(jsonPath("$.components.schemas.PostImageForm.properties.image.format").value("binary"))
				.andExpect(jsonPath("$.components.schemas.PostImageForm.required[0]").value("body"));
	}

	@Test
	void ログインの札と日本語の見出しが入っている() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.tags[*].name").value(hasItems("認証", "投稿", "コメント")));
	}

	@Test
	void Swaggerの画面も開く() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

}
