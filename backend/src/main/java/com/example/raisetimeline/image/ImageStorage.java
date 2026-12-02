package com.example.raisetimeline.image;

// 画像の置き場所への約束（保存・削除・表示の URL）。本物は S3ImageStorage。
// 自動テストでは、代役に差し替える（本物の S3 には触れない）。
// key は、置き場所の中での名前（例：posts/ランダムな名前.png）
public interface ImageStorage {

	void save(String key, byte[] data, String contentType);

	void delete(String key);

	// ブラウザが画像を表示するときの URL（バケットは、読むことだけ公開。IMG-1）
	String publicUrl(String key);

	// key が null（画像なし・アイコン未設定）なら null。投稿の画像・アイコンの URL を作る所で、共通に使う
	static String urlOrNull(ImageStorage storage, String key) {
		return key == null ? null : storage.publicUrl(key);
	}

}
