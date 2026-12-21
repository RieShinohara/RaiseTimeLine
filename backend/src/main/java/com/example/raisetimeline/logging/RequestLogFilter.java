package com.example.raisetimeline.logging;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 1 回の通信（リクエスト）ごとに、次の 2 つをする。
// ① traceId（その通信だけの ID）と userId（ログイン中の人の番号）を、全部のログに付ける（MDC）。
//    1 回の操作のログを、あとから ID でつなげて読める
// ② 通信が終わったら、アクセスログを 1 行出す（method・endpoint・httpStatus・duration_ms）
//
// 出さない物：URL の「?」以降（検索の言葉に名前が入る）、本文、ヘッダー（札が入る）、メールアドレス、ユーザー名
@Component
public class RequestLogFilter extends OncePerRequestFilter {

	static final String TRACE_ID = "traceId";
	static final String USER_ID = "userId";

	private static final Logger LOG = LoggerFactory.getLogger("access");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain chain) throws ServletException, IOException {
		long start = System.nanoTime();
		MDC.put(TRACE_ID, UUID.randomUUID().toString());
		Long userId = currentUserId();
		if (userId != null) {
			MDC.put(USER_ID, String.valueOf(userId));
		}
		try {
			chain.doFilter(request, response);
		}
		finally {
			// 想定外のエラーは、ApiExceptionHandler が 500 にするので、ここでは 500 として見える
			int status = response.getStatus();
			logAccess(request, status, (System.nanoTime() - start) / 1_000_000);
			MDC.remove(TRACE_ID);
			MDC.remove(USER_ID);
		}
	}

	private static Long currentUserId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof Long id) {
			return id;
		}
		return null;
	}

	private static void logAccess(HttpServletRequest request, int status, long durationMs) {
		// 500 番台はサーバーの故障なので ERROR。400 番台（入力ミス・ログインなど）は、普通に起こるので INFO
		Level level = status >= 500 ? Level.ERROR : Level.INFO;
		LOG.atLevel(level)
				.addKeyValue("method", request.getMethod())
				.addKeyValue("endpoint", endpointOf(request))
				.addKeyValue("httpStatus", status)
				.addKeyValue("duration_ms", durationMs)
				.log("アクセス");
	}

	// 「/api/posts/10」ではなく「/api/posts/{id}」の型で出す（数字が違っても、同じ入口として数えるため）。
	// どの入口にも当てはまらなかった通信（存在しない URL）は、実際の URL を出さず、UNMATCHED とする
	private static String endpointOf(HttpServletRequest request) {
		Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
		return pattern == null ? "UNMATCHED" : pattern.toString();
	}

}
