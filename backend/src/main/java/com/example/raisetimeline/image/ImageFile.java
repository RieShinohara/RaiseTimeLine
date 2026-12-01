package com.example.raisetimeline.image;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import com.example.raisetimeline.auth.ApiException;

// 確認が済んだ画像（中身と種類）。サーバー側で、大きさと種類を必ず確かめる（docs/features/03-image.md）
public record ImageFile(byte[] data, ImageType type) {

	// 5MB まで（IMG-3）。application.yml の spring.servlet.multipart.max-file-size と合わせる
	public static final long MAX_BYTES = 5L * 1024 * 1024;

	public static final String TOO_LARGE_MESSAGE = "画像は 5MB までです";

	public static ImageFile from(MultipartFile file) {
		if (file.isEmpty()) {
			throw badRequest("画像のファイルが空です");
		}
		if (file.getSize() > MAX_BYTES) {
			throw badRequest(TOO_LARGE_MESSAGE);
		}
		byte[] data;
		try {
			data = file.getBytes();
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		ImageType type = ImageType.detect(data)
				.orElseThrow(() -> badRequest("画像は JPEG・PNG・GIF・WebP にしてください"));
		return new ImageFile(data, type);
	}

	private static ApiException badRequest(String message) {
		return new ApiException(HttpStatus.BAD_REQUEST, message);
	}

}
