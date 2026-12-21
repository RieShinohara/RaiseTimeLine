package com.example.raisetimeline.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.FilterChain;

// アクセスログの記録係（RequestLogFilter）だけを確かめる。Spring も DB も起動しない
class RequestLogFilterTests {

	private final RequestLogFilter filter = new RequestLogFilter();

	private final Logger accessLog = (Logger) LoggerFactory.getLogger("access");

	// 出たログを、画面ではなく、手元のリストに集める
	private final ListAppender<ILoggingEvent> logs = new ListAppender<>() {
		@Override
		protected void append(ILoggingEvent event) {
			// MDC（traceId・userId）は、通信が終わると消えるので、この時点で写し取る
			event.prepareForDeferredProcessing();
			super.append(event);
		}
	};

	@BeforeEach
	void setUp() {
		logs.start();
		accessLog.addAppender(logs);
	}

	@AfterEach
	void tearDown() {
		accessLog.detachAppender(logs);
		SecurityContextHolder.clearContext();
	}

	private static MockHttpServletRequest request() {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/posts/10");
		request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/posts/{id}");
		return request;
	}

	// 通信を 1 回流して、出たアクセスログ（1 行）を返す。status は、応答の番号
	private ILoggingEvent run(MockHttpServletRequest request, int status) throws Exception {
		FilterChain chain = (req, res) -> ((MockHttpServletResponse) res).setStatus(status);
		filter.doFilter(request, new MockHttpServletResponse(), chain);
		assertThat(logs.list).hasSize(1);
		return logs.list.get(0);
	}

	private static List<String> fields(ILoggingEvent event) {
		return event.getKeyValuePairs().stream().map(pair -> pair.key + "=" + pair.value).collect(Collectors.toList());
	}

	@Test
	void 方法と入口の型と番号とかかった時間を出す() throws Exception {
		ILoggingEvent event = run(request(), 200);

		assertThat(event.getLevel()).isEqualTo(Level.INFO);
		assertThat(fields(event)).contains("method=GET", "endpoint=/api/posts/{id}", "httpStatus=200")
				.anyMatch(field -> field.startsWith("duration_ms="));
	}

	// 境目：499 までは INFO、500 からは ERROR
	@Test
	void 利用者側の失敗はINFOのまま() throws Exception {
		assertThat(run(request(), 499).getLevel()).isEqualTo(Level.INFO);
	}

	@Test
	void サーバー側の失敗はERROR() throws Exception {
		assertThat(run(request(), 500).getLevel()).isEqualTo(Level.ERROR);
	}

	@Test
	void ログイン中ならuserIdと毎回のtraceIdが付き終わると消える() throws Exception {
		SecurityContextHolder.getContext()
				.setAuthentication(new UsernamePasswordAuthenticationToken(7L, null, List.of()));

		ILoggingEvent event = run(request(), 200);

		assertThat(event.getMDCPropertyMap()).containsEntry("userId", "7").containsKey("traceId");
		// 次の通信に、前の人の番号が残らないこと
		assertThat(MDC.get("userId")).isNull();
		assertThat(MDC.get("traceId")).isNull();
	}

	@Test
	void ログインなしならuserIdは付かない() throws Exception {
		assertThat(run(request(), 200).getMDCPropertyMap()).doesNotContainKey("userId");
	}

	@Test
	void 検索の言葉と札はログに出さない() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
		request.setQueryString("q=secret-word");
		request.addHeader("Authorization", "Bearer secret-token");

		ILoggingEvent event = run(request, 200);

		// 入口の型が分からないときは、実際の URL を出さない
		assertThat(fields(event)).contains("endpoint=UNMATCHED");
		assertThat(event.getFormattedMessage() + fields(event) + event.getMDCPropertyMap())
				.doesNotContain("secret-word", "secret-token");
	}

}
