package com.example.raisetimeline.post;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.auth.User;
import com.example.raisetimeline.auth.UserMapper;

// MyBatis（Mapper と XML の SQL）だけを確かめる。画面や API は動かさない。
// テストの DB は、使い捨ての PostgreSQL。1 件のテストが終わるたびに、入れたデータは取り消される
@MybatisTest
// 「テスト用の組み込み DB（H2 など）に置き換える」動きを止めて、下の PostgreSQL を使う
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PostMapperTests {

	@Autowired
	private PostMapper postMapper;

	@Autowired
	private UserMapper userMapper;

	private Long aliceId;
	private Long bobId;

	// 準備：2 人のユーザー（架空）
	@BeforeEach
	void createUsers() {
		aliceId = createUser("alice");
		bobId = createUser("bob");
	}

	@Test
	void beforeが空なら新しい順に全部返る() {
		Long first = createPost(aliceId, "1つ目");
		Long second = createPost(bobId, "2つ目");

		assertThat(postMapper.findOlderThan(null, 10))
				.extracting(Post::getId)
				.containsExactly(second, first);
	}

	@Test
	void beforeを指定するとそれより古い投稿だけで同じidは含まない() {
		Long first = createPost(aliceId, "1つ目");
		Long second = createPost(aliceId, "2つ目");
		createPost(aliceId, "3つ目");

		assertThat(postMapper.findOlderThan(second, 10))
				.extracting(Post::getId)
				.containsExactly(first);
	}

	@Test
	void limitの件数までしか返らない() {
		createPost(aliceId, "1つ目");
		Long second = createPost(aliceId, "2つ目");
		Long third = createPost(aliceId, "3つ目");

		assertThat(postMapper.findOlderThan(null, 2))
				.extracting(Post::getId)
				.containsExactly(third, second);
	}

	@Test
	void 本人のidなら本文を更新できる() {
		Long id = createPost(aliceId, "直す前");

		int count = postMapper.updateBody(id, aliceId, "直した後");

		assertThat(count).isEqualTo(1);
		assertThat(postMapper.findById(id).getBody()).isEqualTo("直した後");
	}

	@Test
	void 他の人のidでは更新も削除も0件で投稿は変わらない() {
		Long id = createPost(aliceId, "aliceの投稿");

		assertThat(postMapper.updateBody(id, bobId, "書き換え")).isZero();
		assertThat(postMapper.deleteById(id, bobId)).isZero();
		assertThat(postMapper.findById(id).getBody()).isEqualTo("aliceの投稿");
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

	private Long createPost(Long userId, String body) {
		Post post = new Post();
		post.setUserId(userId);
		post.setBody(body);
		postMapper.insert(post);
		return post.getId();
	}

}
