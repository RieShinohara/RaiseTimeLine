package com.example.raisetimeline.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.raisetimeline.TestcontainersConfiguration;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

// 「コードから自動で作った API 仕様書」と、コミット済みの docs/api/openapi.json が、一致するかを見張る。
// コード（Controller・DTO）を変えて、仕様書を作り直し忘れると、このテストが失敗する → CI（PR のチェック）が赤くなる。
// 意図した変更のときだけ、作り直す：  .\gradlew.bat test --tests "*OpenApiSnapshotTests" -Dopenapi.update=true
// （作り直したら、docs/api/openapi.json の差分を読んで、意図どおりか確かめてから、コミットする）
@SpringBootTest(properties = { "spring.config.import=optional:file:./no-such-file.properties", "SWAGGER_ENABLED=true" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiSnapshotTests {

	// テストは backend/ で動くので、1 つ上の docs/ を指す
	private static final Path SNAPSHOT_DIR = Path.of("..", "docs", "api");

	private static final Path SNAPSHOT = SNAPSHOT_DIR.resolve("openapi.json");

	private static final JsonMapper MAPPER = JsonMapper.builder()
			.enable(SerializationFeature.INDENT_OUTPUT)
			.enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
			.build();

	@Autowired
	private MockMvc mockMvc;

	@Test
	void 仕様書はコミット済みのdocs_api_openapi_jsonと一致する() throws Exception {
		String raw = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse()
				.getContentAsString(StandardCharsets.UTF_8);
		String actual = normalize(raw);

		if (Boolean.getBoolean("openapi.update")) {
			Files.createDirectories(SNAPSHOT_DIR);
			Files.writeString(SNAPSHOT, actual, StandardCharsets.UTF_8);
			return;
		}

		assertThat(SNAPSHOT)
				.as("docs/api/openapi.json がありません。作る：.\\gradlew.bat test --tests \"*OpenApiSnapshotTests\" -Dopenapi.update=true")
				.exists();
		String expected = Files.readString(SNAPSHOT, StandardCharsets.UTF_8).replace("\r\n", "\n");
		assertThat(actual)
				.as("コードと docs/api/openapi.json がずれています。意図した変更なら、作り直して差分を確かめてコミット："
						+ ".\\gradlew.bat test --tests \"*OpenApiSnapshotTests\" -Dopenapi.update=true")
				.isEqualTo(expected);
	}

	// 毎回同じ形になるように整える：キーの順番をそろえる／実行場所で変わる servers を除く／見出し（tags）を名前の順にする
	@SuppressWarnings("unchecked")
	private static String normalize(String json) throws IOException {
		Map<String, Object> doc = MAPPER.readValue(json, Map.class);
		doc.remove("servers");
		Object tags = doc.get("tags");
		if (tags instanceof List<?> list) {
			((List<Map<String, Object>>) list).sort(Comparator.comparing(tag -> String.valueOf(tag.get("name"))));
		}
		return MAPPER.writeValueAsString(doc).replace("\r\n", "\n") + "\n";
	}

}
