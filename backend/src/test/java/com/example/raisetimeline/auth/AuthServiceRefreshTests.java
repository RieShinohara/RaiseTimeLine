package com.example.raisetimeline.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.raisetimeline.auth.AuthDtos.AccessTokenResponse;

// 札の更新（AuthService.refresh）と、ログアウトの判断だけを確かめる。DB は使わない
class AuthServiceRefreshTests {

	private static final String TOKEN_INVALID = "ログインの期限が切れました。もう一度ログインしてください";

	private UserMapper userMapper;
	private RefreshTokenMapper refreshTokenMapper;
	private JwtService jwtService;
	private AuthService service;
	private User alice;

	// 準備：代役と、登録済みの alice（架空）を用意する
	@BeforeEach
	void setUp() {
		userMapper = mock(UserMapper.class);
		refreshTokenMapper = mock(RefreshTokenMapper.class);
		jwtService = mock(JwtService.class);
		service = new AuthService(userMapper, refreshTokenMapper, mock(PasswordEncoder.class), jwtService, 30);

		alice = new User();
		alice.setId(1L);
		alice.setUsername("alice");
	}

	// 有効な（期限が明日の）札を作る。revoked と期限を変えて、別の札も作れる
	private RefreshToken token(boolean revoked, Instant expiresAt) {
		RefreshToken t = new RefreshToken();
		t.setUserId(1L);
		t.setToken("refresh-1");
		t.setRevoked(revoked);
		t.setExpiresAt(expiresAt);
		return t;
	}

	private Instant tomorrow() {
		return Instant.now().plus(1, ChronoUnit.DAYS);
	}

	private Instant yesterday() {
		return Instant.now().minus(1, ChronoUnit.DAYS);
	}

	@Test
	void 有効な札なら新しいアクセストークンを返す() {
		when(refreshTokenMapper.findByToken("refresh-1")).thenReturn(token(false, tomorrow()));
		when(userMapper.findById(1L)).thenReturn(alice);
		when(jwtService.createAccessToken(alice)).thenReturn("new-access-token");

		AccessTokenResponse response = service.refresh("refresh-1");

		assertThat(response.accessToken()).isEqualTo("new-access-token");
	}

	@Test
	void 存在しない札なら401() {
		when(refreshTokenMapper.findByToken("unknown")).thenReturn(null);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.refresh("unknown"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(TOKEN_INVALID);
	}

	@Test
	void ログアウト済みの札なら401() {
		when(refreshTokenMapper.findByToken("refresh-1")).thenReturn(token(true, tomorrow()));
		when(userMapper.findById(1L)).thenReturn(alice);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.refresh("refresh-1"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(TOKEN_INVALID);
	}

	@Test
	void 期限が切れた札なら401() {
		when(refreshTokenMapper.findByToken("refresh-1")).thenReturn(token(false, yesterday()));
		when(userMapper.findById(1L)).thenReturn(alice);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.refresh("refresh-1"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(TOKEN_INVALID);
	}

	// 札は有効でも、持ち主が（退会などで）もういない場合
	@Test
	void 札の持ち主がいなければ401() {
		when(refreshTokenMapper.findByToken("refresh-1")).thenReturn(token(false, tomorrow()));
		when(userMapper.findById(1L)).thenReturn(null);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.refresh("refresh-1"));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(e.getMessage()).isEqualTo(TOKEN_INVALID);
	}

	@Test
	void ログアウトは札を無効にする指示を出す() {
		service.logout("refresh-1");

		verify(refreshTokenMapper).revokeByToken("refresh-1");
	}

}
