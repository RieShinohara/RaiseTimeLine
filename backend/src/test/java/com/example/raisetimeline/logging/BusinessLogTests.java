package com.example.raisetimeline.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.raisetimeline.auth.AuthDtos.LoginRequest;
import com.example.raisetimeline.auth.AuthService;
import com.example.raisetimeline.auth.JwtService;
import com.example.raisetimeline.auth.RefreshTokenMapper;
import com.example.raisetimeline.auth.User;
import com.example.raisetimeline.auth.UserMapper;
import com.example.raisetimeline.comment.CommentMapper;
import com.example.raisetimeline.image.ImageStorage;
import com.example.raisetimeline.post.Post;
import com.example.raisetimeline.post.PostLikeMapper;
import com.example.raisetimeline.post.PostMapper;
import com.example.raisetimeline.post.PostService;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

// 業務の出来事のログ：何が、どのレベルで出るか。出してはいけない物が出ないか。DB は使わない
class BusinessLogTests {

	private static final String EMAIL = "alice@example.com";

	private final UserMapper userMapper = mock(UserMapper.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final AuthService authService = new AuthService(userMapper, mock(RefreshTokenMapper.class),
			passwordEncoder, mock(JwtService.class), 30);

	private final Logger appLog = (Logger) LoggerFactory.getLogger("com.example.raisetimeline");

	private final ListAppender<ILoggingEvent> logs = new ListAppender<>() {
		@Override
		protected void append(ILoggingEvent event) {
			event.prepareForDeferredProcessing();
			super.append(event);
		}
	};

	@BeforeEach
	void setUp() {
		logs.start();
		appLog.addAppender(logs);
		User alice = new User();
		alice.setId(1L);
		alice.setEmail(EMAIL);
		alice.setUsername("alice");
		alice.setDisplayName("アリス");
		alice.setPasswordHash("test-only-hash");
		when(userMapper.findByEmail(EMAIL)).thenReturn(alice);
	}

	@AfterEach
	void tearDown() {
		appLog.detachAppender(logs);
		MDC.clear();
	}

	// 出たログ 1 件を、文章・項目・MDC をまとめた 1 本の文字列にする（出てはいけない物を調べる）
	private String everything() {
		return logs.list.stream()
				.map(event -> event.getFormattedMessage() + event.getKeyValuePairs() + event.getMDCPropertyMap())
				.collect(Collectors.joining());
	}

	private ILoggingEvent onlyLog() {
		assertThat(logs.list).hasSize(1);
		return logs.list.get(0);
	}

	@Test
	void ログイン成功はINFOで利用者の番号が付く() {
		when(passwordEncoder.matches("password1", "test-only-hash")).thenReturn(true);

		authService.login(new LoginRequest(EMAIL, "password1"));

		assertThat(onlyLog().getLevel()).isEqualTo(Level.INFO);
		assertThat(onlyLog().getMDCPropertyMap()).containsEntry("userId", "1");
		assertThat(everything()).doesNotContain(EMAIL, "password1", "test-only-hash");
	}

	@Test
	void パスワード違いはWARNで狙われた番号だけが残る() {
		catchThrowable(() -> authService.login(new LoginRequest(EMAIL, "wrong-pass1")));

		assertThat(onlyLog().getLevel()).isEqualTo(Level.WARN);
		assertThat(onlyLog().getKeyValuePairs().toString()).contains("targetUserId", "1");
		assertThat(onlyLog().getMDCPropertyMap()).doesNotContainKey("userId");
		assertThat(everything()).doesNotContain(EMAIL, "wrong-pass1", "test-only-hash");
	}

	@Test
	void 登録のないメールの失敗はWARNで番号もメールも残らない() {
		catchThrowable(() -> authService.login(new LoginRequest("nobody@example.com", "password1")));

		assertThat(onlyLog().getLevel()).isEqualTo(Level.WARN);
		assertThat(onlyLog().getKeyValuePairs()).isNullOrEmpty();
		assertThat(everything()).doesNotContain("nobody@example.com", "password1");
	}

	@Test
	void 投稿の作成と削除はINFOで本文は残らない() {
		PostMapper postMapper = mock(PostMapper.class);
		PostService postService = new PostService(postMapper, mock(PostLikeMapper.class), mock(CommentMapper.class),
				mock(ImageStorage.class));
		Post saved = new Post();
		saved.setId(10L);
		saved.setUserId(1L);
		saved.setBody("ひみつの本文");
		doAnswer(call -> {
			call.<Post>getArgument(0).setId(10L);
			return null;
		}).when(postMapper).insert(any(Post.class));
		when(postMapper.findById(10L)).thenReturn(saved);
		when(postMapper.deleteById(10L, 1L)).thenReturn(1);

		postService.create(1L, "ひみつの本文", null);
		postService.delete(1L, 10L);

		assertThat(logs.list).extracting(ILoggingEvent::getLevel).containsExactly(Level.INFO, Level.INFO);
		assertThat(logs.list).extracting(event -> event.getKeyValuePairs().toString())
				.allMatch(pairs -> pairs.contains("postId") && pairs.contains("10"));
		assertThat(everything()).doesNotContain("ひみつの本文");
	}

}
