package com.example.raisetimeline.image;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

// 受け付ける画像の種類（IMG-3）。ファイル名や、送られてきた種類の申告は信じず、
// ファイルの先頭の「目印」（中身）で見分ける。画像として壊れていないかまでは、見ない
public enum ImageType {

	JPEG("image/jpeg", "jpg"),
	PNG("image/png", "png"),
	GIF("image/gif", "gif"),
	WEBP("image/webp", "webp");

	private static final byte[] JPEG_HEAD = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
	private static final byte[] PNG_HEAD = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };

	private final String contentType;
	private final String extension;

	ImageType(String contentType, String extension) {
		this.contentType = contentType;
		this.extension = extension;
	}

	public String contentType() {
		return contentType;
	}

	public String extension() {
		return extension;
	}

	// どれにも当てはまらなければ、空
	public static Optional<ImageType> detect(byte[] data) {
		if (matches(data, 0, JPEG_HEAD)) {
			return Optional.of(JPEG);
		}
		if (matches(data, 0, PNG_HEAD)) {
			return Optional.of(PNG);
		}
		if (matches(data, 0, ascii("GIF87a")) || matches(data, 0, ascii("GIF89a"))) {
			return Optional.of(GIF);
		}
		// WebP は、「RIFF」＋大きさ 4 バイト＋「WEBP」
		if (matches(data, 0, ascii("RIFF")) && matches(data, 8, ascii("WEBP"))) {
			return Optional.of(WEBP);
		}
		return Optional.empty();
	}

	private static byte[] ascii(String text) {
		return text.getBytes(StandardCharsets.US_ASCII);
	}

	private static boolean matches(byte[] data, int from, byte[] expected) {
		return data.length >= from + expected.length
				&& Arrays.equals(data, from, from + expected.length, expected, 0, expected.length);
	}

}
