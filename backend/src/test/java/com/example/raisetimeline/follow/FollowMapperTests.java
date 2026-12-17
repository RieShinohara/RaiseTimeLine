package com.example.raisetimeline.follow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.auth.User;
import com.example.raisetimeline.auth.UserMapper;

// フォローの SQL だけを確かめる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class FollowMapperTests {

	@Autowired
	private FollowMapper followMapper;

	@Autowired
	private UserMapper userMapper;

	@Test
	void 同じ相手を2回フォローしても1件のままで向きも区別する() {
		Long aliceId = createUser("alice");
		Long bobId = createUser("bob");

		assertThat(followMapper.insert(aliceId, bobId)).isEqualTo(1);
		assertThat(followMapper.insert(aliceId, bobId)).isZero();

		// alice → bob のフォロー。bob のフォロワーは 1 人、alice のフォロワーは 0 人
		assertThat(followMapper.countFollowers(bobId)).isEqualTo(1);
		assertThat(followMapper.countFollowers(aliceId)).isZero();
		assertThat(followMapper.countFollowing(aliceId)).isEqualTo(1);
	}

	private Long createUser(String name) {
		User user = new User();
		user.setEmail(name + "@example.com");
		user.setUsername(name);
		user.setDisplayName(name);
		user.setPasswordHash("test-only-hash");
		userMapper.insert(user);
		return user.getId();
	}

}
