package com.example.raisetimeline.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// 想定外のエラーの扱いを確かめる。わざと失敗する、テスト専用の入口を使う
@ExtendWith(OutputCaptureExtension.class)
class ApiExceptionHandlerTests {

	@RestController
	static class BrokenController {

		@GetMapping("/test/broken")
		String broken() {
			throw new IllegalStateException("internal-detail");
		}

		@GetMapping("/test/missing")
		String missing() {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}

	}

	private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new BrokenController())
			.setControllerAdvice(new ApiExceptionHandler())
			.build();

	@Test
	void 想定外のエラーは500で中身を見せずログには残す(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/test/broken"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("サーバーでエラーが起きました"))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("internal-detail"))));

		// 調べる人は、ログで原因が分かる
		assertThat(output).contains("想定外のエラーが起きました", "internal-detail");
	}

	// Spring が番号を決めている例外は、500 に化けさせない
	@Test
	void 見つからないは404のまま() throws Exception {
		mockMvc.perform(get("/test/missing")).andExpect(status().isNotFound());
	}

	@Test
	void 方法の違いは405のまま() throws Exception {
		mockMvc.perform(post("/test/broken")).andExpect(status().isMethodNotAllowed());
	}

}
