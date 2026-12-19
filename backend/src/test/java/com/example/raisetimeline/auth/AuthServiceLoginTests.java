package com.example.raisetimeline.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.raisetimeline.auth.AuthDtos.LoginRequest;
import com.example.raisetimeline.auth.AuthDtos.LoginResponse;

// ログイン（AuthService.login）の判断だけを確かめる。DB も、本物の暗号化も使わない。
// 部品（Mapper・暗号化・札の発行）は、すべて代役にして、「こう答えて」と台本を渡す
class AuthServiceLoginTests {

	private static final String LOGIN_FAILED = "メールアドレスかパスワードが違います";

	private UserMapper userMapper;
	private RefreshTokenMapper refreshTokenMapper;
	private PasswordEncoder passwordEncoder;
	private JwtService jwtService;
	private AuthService service;
	private User alice;

	// 準備：すべてのテストの前に、代役と、登録済みの alice（架空）を用意する
	@BeforeEach
	void setUp() {
		userMapper = mock(UserMapper.class);
		refreshTokenMapper = mock(RefreshTokenMapper.class);
		passwordEncoder = mock(PasswordEncoder.class);
		jwtService = mock(JwtService.class);
		service = new AuthService(userMapper, refreshTokenMapper, passwordEncoder, jwtService, 30);

		alice = new User();
		alice.setId(1L);
		alice.setEmail("alice@example.com");
		alice.setUsername("alice");
		alice.setDisplayName("アリス");
		alice.setPasswordHash("test-only-hash");
	}

	@Test
	void メールが登録されていなければ401() {
		when(userMapper.findByEmail("nobody@example.com")).thenReturn(null);

		ApiException e = catchThrowableOfType(ApiException.class,
				() -> service.login(new LoginRequest("nobody@example.com", "password1")));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(LOGIN_FAILED);
	}

	@Test
	void パスワードが違っても401で文言はメールがない場合と同じ() {
		when(userMapper.findByEmail("alice@example.com")).thenReturn(alice);
		when(passwordEncoder.matches("wrong-pass1", "test-only-hash")).thenReturn(false);

		ApiException e = catchThrowableOfType(ApiException.class,
				() -> service.login(new LoginRequest("alice@example.com", "wrong-pass1")));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(LOGIN_FAILED);
		// 台本の書き忘れに気づくため：パスワードの照合が、本当に行われた（台本の相手が呼ばれた）ことも確かめる
		verify(passwordEncoder).matches("wrong-pass1", "test-only-hash");
	}

	@Test
	void 成功するとメールの大文字と前後の空白を直して探し札を返す() {
		when(userMapper.findByEmail("alice@example.com")).thenReturn(alice);
		when(passwordEncoder.matches("password1", "test-only-hash")).thenReturn(true);
		when(jwtService.createAccessToken(alice)).thenReturn("access-token");

		LoginResponse response = service.login(new LoginRequest("  Alice@Example.COM ", "password1"));

		assertThat(response.accessToken()).isEqualTo("access-token");
		assertThat(response.refreshToken()).isNotBlank();
		assertThat(response.user().username()).isEqualTo("alice");
		// 新しいリフレッシュトークンを、DB に 1 回入れた
		verify(refreshTokenMapper).insert(any(RefreshToken.class));
	}

	// 72 バイトまでは、普通に照合する（境目の「ぎりぎり成功」）
	@Test
	void パスワードが72バイトなら照合する() {
		String password = "a".repeat(72);
		when(userMapper.findByEmail("alice@example.com")).thenReturn(alice);
		when(passwordEncoder.matches(password, "test-only-hash")).thenReturn(true);
		when(jwtService.createAccessToken(alice)).thenReturn("access-token");

		LoginResponse response = service.login(new LoginRequest("alice@example.com", password));

		assertThat(response.accessToken()).isEqualTo("access-token");
	}

	// 73 バイトからは、照合せずに 401（境目の「ぎりぎり失敗」）。照合の部品が「合う」と答えるとしても、通さない
	@Test
	void パスワードが73バイトなら照合せずに401() {
		String password = "a".repeat(73);
		when(userMapper.findByEmail("alice@example.com")).thenReturn(alice);
		when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

		ApiException e = catchThrowableOfType(ApiException.class,
				() -> service.login(new LoginRequest("alice@example.com", password)));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		verify(passwordEncoder, never()).matches(anyString(), anyString());
	}

	// 数えるのは「文字数」ではなく「バイト数」。「あ」は 1 文字で 3 バイト（25 文字＝75 バイト）
	@Test
	void 日本語は文字数ではなくバイト数で数えて401() {
		String password = "あ".repeat(25);
		when(userMapper.findByEmail("alice@example.com")).thenReturn(alice);

		ApiException e = catchThrowableOfType(ApiException.class,
				() -> service.login(new LoginRequest("alice@example.com", password)));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		verify(passwordEncoder, never()).matches(anyString(), anyString());
	}

}
