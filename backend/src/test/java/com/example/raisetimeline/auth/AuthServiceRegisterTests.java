package com.example.raisetimeline.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.raisetimeline.auth.AuthDtos.RegisterRequest;
import com.example.raisetimeline.auth.AuthDtos.UserResponse;

// 登録（AuthService.register）の判断だけを確かめる。DB も、本物の暗号化も使わない
class AuthServiceRegisterTests {

	private UserMapper userMapper;
	private PasswordEncoder passwordEncoder;
	private AuthService service;

	// 準備：すべてのテストの前に、代役と、確かめる対象（service）を用意する
	@BeforeEach
	void setUp() {
		userMapper = mock(UserMapper.class);
		passwordEncoder = mock(PasswordEncoder.class);
		service = new AuthService(userMapper, mock(RefreshTokenMapper.class), passwordEncoder,
				mock(JwtService.class), 30);
	}

	@Test
	void メールがすでに使われていれば409で保存しない() {
		// 準備：このメールは「登録済み」と答える台本
		when(userMapper.existsByEmail("alice@example.com")).thenReturn(true);

		// 実行
		ApiException e = catchThrowableOfType(ApiException.class, () -> service.register(
				new RegisterRequest("alice@example.com", "password1", "alice", "アリス")));

		// 確認：結果（409）と、「呼ばれなかったこと」
		assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(e.getMessage()).isEqualTo("このメールアドレスは、すでに使われています");
		verify(userMapper, never()).insert(any(User.class));
	}

	@Test
	void ユーザー名がすでに使われていれば409で保存しない() {
		when(userMapper.existsByEmail("alice@example.com")).thenReturn(false);
		when(userMapper.existsByUsername("alice")).thenReturn(true);

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.register(
				new RegisterRequest("alice@example.com", "password1", "alice", "アリス")));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(e.getMessage()).isEqualTo("このユーザー名は、すでに使われています");
		verify(userMapper, never()).insert(any(User.class));
	}

	@Test
	void 成功するとメールを整えて暗号化したパスワードで保存する() {
		// 準備：重複なし（初期値の false のまま）。暗号化の代役は「password1 → test-only-hash」と答える
		when(passwordEncoder.encode("password1")).thenReturn("test-only-hash");

		// 実行：メールは大文字・前後に空白つきで渡す
		UserResponse response = service.register(
				new RegisterRequest("  Alice@Example.COM ", "password1", "alice", "アリス"));

		// 確認：insert に渡された User を受け取って、中身を見る
		ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
		verify(userMapper).insert(saved.capture());
		assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
		assertThat(saved.getValue().getPasswordHash()).isEqualTo("test-only-hash");
		// 返事には、メール・ユーザー名・表示名が入る（パスワードの入れ物は、返事の形にそもそもない）
		assertThat(response.email()).isEqualTo("alice@example.com");
		assertThat(response.username()).isEqualTo("alice");
		assertThat(response.displayName()).isEqualTo("アリス");
	}

	// 「確認」と「保存」の間に、別の人が同じ値で登録した場合。DB の重複エラーを、409 にする
	@Test
	void 同時登録でDBが重複エラーを出しても409() {
		doThrow(new DuplicateKeyException("duplicate")).when(userMapper).insert(any(User.class));

		ApiException e = catchThrowableOfType(ApiException.class, () -> service.register(
				new RegisterRequest("alice@example.com", "password1", "alice", "アリス")));

		assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(e.getMessage()).isEqualTo("メールアドレスかユーザー名が、すでに使われています");
	}

}
