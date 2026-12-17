package com.example.raisetimeline.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.auth.UserMapper.UserSearchRow;

// ユーザーの SQL だけを確かめる（PostMapperTests と同じ形）
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class UserMapperTests {

	@Autowired
	private UserMapper userMapper;

	@Test
	void ユーザー名は大文字で探しても見つかりいなければnull() {
		createUser("alice", "アリス");

		assertThat(userMapper.findByUsername("ALICE").getUsername()).isEqualTo("alice");
		assertThat(userMapper.findByUsername("nobody")).isNull();
	}

	@Test
	void 検索は大文字小文字を区別せずユーザー名でも表示名でも当たる() {
		createUser("alice", "アリス");
		createUser("bob", "ALIの友だち");
		createUser("carol", "キャロル");

		assertThat(userMapper.search("%Ali%", 10))
				.extracting(UserSearchRow::username)
				.containsExactly("alice", "bob");
	}

	// 「_」は、そのままだと「どんな 1 文字でも」の意味。前に \ を付けると、ただの「_」になる
	@Test
	void 前に円記号を付けたアンダースコアはただの文字として探す() {
		createUser("a_b", "一");
		createUser("axb", "二");

		assertThat(userMapper.search("%a\\_b%", 10))
				.extracting(UserSearchRow::username)
				.containsExactly("a_b");
	}

	// 「%」は、そのままだと「何文字でも」の意味
	@Test
	void 前に円記号を付けたパーセントはただの文字として探す() {
		createUser("alice", "100%");
		createUser("bob", "100点");

		assertThat(userMapper.search("%100\\%%", 10))
				.extracting(UserSearchRow::username)
				.containsExactly("alice");
	}

	private void createUser(String username, String displayName) {
		User user = new User();
		user.setEmail(username + "@example.com");
		user.setUsername(username);
		user.setDisplayName(displayName);
		user.setPasswordHash("test-only-hash");
		userMapper.insert(user);
	}

}
