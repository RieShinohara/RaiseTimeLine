package com.example.raisetimeline.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.example.raisetimeline.TestcontainersConfiguration;

import tools.jackson.databind.ObjectMapper;

// 実際の設定（application.yml）で、ログが JSON になり、項目名が講義の指定どおりかを確かめる
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class JsonLogFormatTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void アクセスログはJSONで指定の項目名になる(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/api/posts"));

		String line = output.getOut().lines()
				.filter(text -> text.contains("\"アクセス\""))
				.findFirst()
				.orElseThrow();
		Map<?, ?> log = new ObjectMapper().readValue(line, Map.class);

		assertThat(log.keySet().stream().map(Object::toString))
				.contains("timestamp", "level", "service", "traceId", "message", "duration_ms")
				.doesNotContain("@timestamp", "@version", "level_value");
		assertThat(log.get("service")).isEqualTo("raise-timeline");
		assertThat(log.get("endpoint")).isEqualTo("/api/posts");
	}

}
