package com.example.raisetimeline.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.raisetimeline.TestcontainersConfiguration;

// 本番を守るテスト：何も設定しないとき、API 仕様書と Swagger の画面は、閉じている（404）。
// 手元の .env に SWAGGER_ENABLED=true があっても、結果が変わらないように、テストの中では .env を読まない
@SpringBootTest(properties = "spring.config.import=optional:file:./no-such-file.properties")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SwaggerClosedByDefaultTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 既定では仕様書は閉じている() throws Exception {
		mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
	}

	@Test
	void 既定ではSwaggerの画面も閉じている() throws Exception {
		mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
	}

}
