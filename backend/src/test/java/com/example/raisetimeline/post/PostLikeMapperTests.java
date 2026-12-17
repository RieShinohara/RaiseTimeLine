package com.example.raisetimeline.post;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.example.raisetimeline.TestcontainersConfiguration;
import com.example.raisetimeline.auth.User;
import com.example.raisetimeline.auth.UserMapper;
import com.example.raisetimeline.post.PostLikeMapper.LikeCount;

// いいねの SQL だけを確かめる
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PostLikeMapperTests {

	@Autowired
	private PostLikeMapper postLikeMapper;

	@Autowired
	private PostMapper postMapper;

	@Autowired
	private UserMapper userMapper;

	private Long aliceId;
	private Long bobId;

	@BeforeEach
	void createUsers() {
		aliceId = createUser("alice");
		bobId = createUser("bob");
	}

	@Test
	void 同じ人が2回いいねしても1件のまま() {
		Long postId = createPost();

		assertThat(postLikeMapper.insert(postId, bobId)).isEqualTo(1);
		assertThat(postLikeMapper.insert(postId, bobId)).isZero();
		assertThat(postLikeMapper.countByPostId(postId)).isEqualTo(1);
	}

	@Test
	void まとめて数えると投稿ごとの数になり0件の投稿は結果に出ない() {
		Long liked = createPost();
		Long notLiked = createPost();
		postLikeMapper.insert(liked, aliceId);
		postLikeMapper.insert(liked, bobId);

		assertThat(postLikeMapper.countByPostIds(List.of(liked, notLiked)))
				.containsExactly(new LikeCount(liked, 2));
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

	private Long createPost() {
		Post post = new Post();
		post.setUserId(aliceId);
		post.setBody("テストの投稿");
		postMapper.insert(post);
		return post.getId();
	}

}
