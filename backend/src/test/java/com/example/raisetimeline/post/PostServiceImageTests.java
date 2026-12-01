package com.example.raisetimeline.post;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import com.example.raisetimeline.comment.CommentMapper;
import com.example.raisetimeline.image.ImageStorage;

// DB の保存に失敗する場面は、通しのテストでは作りにくいので、Mapper を代役にして確かめる
class PostServiceImageTests {

	@Test
	void DBに保存できなければ置いた画像を削除する() {
		PostMapper postMapper = mock(PostMapper.class);
		ImageStorage imageStorage = mock(ImageStorage.class);
		PostService service = new PostService(postMapper, mock(PostLikeMapper.class), mock(CommentMapper.class),
				imageStorage);
		doThrow(new IllegalStateException("テスト用の失敗")).when(postMapper).insert(any());
		byte[] png = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

		assertThatThrownBy(() -> service.create(1L, "本文",
				new MockMultipartFile("image", "a.png", "image/png", png)))
				.isInstanceOf(IllegalStateException.class);

		ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
		verify(imageStorage).save(key.capture(), any(), anyString());
		verify(imageStorage).delete(key.getValue());
	}

}
