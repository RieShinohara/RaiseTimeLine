package com.example.raisetimeline.profile;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.raisetimeline.auth.ApiException;
import com.example.raisetimeline.auth.User;
import com.example.raisetimeline.auth.UserMapper;
import com.example.raisetimeline.follow.FollowMapper;
import com.example.raisetimeline.image.ImageFile;
import com.example.raisetimeline.image.ImageStorage;
import com.example.raisetimeline.post.PostDtos.PostPageResponse;
import com.example.raisetimeline.post.PostService;
import com.example.raisetimeline.profile.ProfileDtos.ProfileResponse;
import com.example.raisetimeline.profile.ProfileDtos.ProfileUpdateRequest;

// プロフィールの取得・編集と、そのユーザーの投稿の一覧。取得と一覧は、ログインなしでも見られる（PF-5）
@Service
public class ProfileService {

	private static final Logger LOG = LoggerFactory.getLogger(ProfileService.class);

	private final UserMapper userMapper;
	private final FollowMapper followMapper;
	private final PostService postService;
	private final ImageStorage imageStorage;

	public ProfileService(UserMapper userMapper, FollowMapper followMapper, PostService postService,
			ImageStorage imageStorage) {
		this.userMapper = userMapper;
		this.followMapper = followMapper;
		this.postService = postService;
		this.imageStorage = imageStorage;
	}

	// viewerId：ログイン中の人（ログインなしは null）
	public ProfileResponse get(String username, Long viewerId) {
		return toResponse(requireUser(username), viewerId);
	}

	// 編集は、本人だけ。他の人のプロフィールは、サーバー側でも拒否する
	public ProfileResponse update(String username, Long viewerId, ProfileUpdateRequest request) {
		User user = requireUser(username);
		if (!user.getId().equals(viewerId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "他の人のプロフィールは、編集できません");
		}
		// 確かめたあとに、アカウントが消された場合は、0 件になる → 404
		if (userMapper.updateProfile(user.getId(), request.displayName(), request.bio()) == 0) {
			throw notFound();
		}
		User updated = userMapper.findById(user.getId());
		if (updated == null) {
			throw notFound();
		}
		return toResponse(updated, viewerId);
	}

	// アイコン画像の設定・差し替え（本人だけ）。順番：画像の確認 → S3 に保存 → DB を更新 → 古い画像を消す。
	// 新しい画像の保存に成功してから、古い画像を消す（失敗したら、消さない。IMG-5）
	public ProfileResponse updateIcon(String username, Long viewerId, MultipartFile image) {
		User user = requireOwnUser(username, viewerId);
		ImageFile file = ImageFile.from(image);
		String newKey = saveIcon(file);
		boolean updated;
		try {
			updated = userMapper.updateIconKey(user.getId(), newKey) > 0;
		}
		catch (RuntimeException e) {
			// DB に入れられなかったら、先に置いた画像を消す（誰のアイコンにもならない画像を残さない）
			deleteImageQuietly(newKey);
			throw e;
		}
		if (!updated) {
			// 確かめたあとに、アカウントが消された
			deleteImageQuietly(newKey);
			throw notFound();
		}
		deleteImageQuietly(user.getIconKey());
		return toResponse(requireUser(username), viewerId);
	}

	// アイコン画像を外す（本人だけ）。DB を直してから、S3 の画像を消す。未設定のときに押しても、結果は同じ
	public ProfileResponse removeIcon(String username, Long viewerId) {
		User user = requireOwnUser(username, viewerId);
		if (userMapper.updateIconKey(user.getId(), null) == 0) {
			throw notFound();
		}
		deleteImageQuietly(user.getIconKey());
		return toResponse(requireUser(username), viewerId);
	}

	// 置き場所の名前は、推測できないもの（IMG-1）。S3 に保存できなければ、DB は変えない
	private String saveIcon(ImageFile file) {
		String key = "icons/" + UUID.randomUUID() + "." + file.type().extension();
		try {
			imageStorage.save(key, file.data(), file.type().contentType());
		}
		catch (RuntimeException e) {
			LOG.error("アイコン画像を保存できませんでした: {}", key, e);
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "画像を保存できませんでした");
		}
		return key;
	}

	// 消せなくても、利用者の操作は失敗にしない（ログに残す。画像が S3 に残ることがある）
	private void deleteImageQuietly(String key) {
		if (key == null) {
			return;
		}
		try {
			imageStorage.delete(key);
		}
		catch (RuntimeException e) {
			LOG.warn("アイコン画像を削除できませんでした: {}", key, e);
		}
	}

	private User requireOwnUser(String username, Long viewerId) {
		User user = requireUser(username);
		if (!user.getId().equals(viewerId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "他の人のアイコンは、変えられません");
		}
		return user;
	}

	public PostPageResponse listPosts(String username, Long before, int size, Long viewerId) {
		User user = requireUser(username);
		return postService.listByUserId(user.getId(), before, size, viewerId);
	}

	private ProfileResponse toResponse(User user, Long viewerId) {
		boolean followedByMe = viewerId != null && followMapper.exists(viewerId, user.getId());
		return new ProfileResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getBio(),
				ImageStorage.urlOrNull(imageStorage, user.getIconKey()), followMapper.countFollowing(user.getId()), followMapper.countFollowers(user.getId()), followedByMe);
	}

	private User requireUser(String username) {
		User user = userMapper.findByUsername(username);
		if (user == null) {
			throw notFound();
		}
		return user;
	}

	private static ApiException notFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "ユーザーが見つかりません");
	}

}
