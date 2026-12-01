package com.example.raisetimeline.image;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

// 画像を S3 に置く。鍵はここに書かない：手元では AWS CLI の設定、EC2 では IAM ロールを、
// AWS の部品が自動で探して使う
@Component
public final class S3ImageStorage implements ImageStorage {

	private final String bucket;
	private final String region;
	private final S3Client s3;

	public S3ImageStorage(@Value("${app.s3.bucket}") String bucket, @Value("${app.s3.region}") String region) {
		this.bucket = bucket;
		this.region = region;
		// ここでは、まだ AWS につながない（保存・削除のときに、初めて通信する）
		this.s3 = S3Client.builder().region(Region.of(region)).build();
	}

	@Override
	public void save(String key, byte[] data, String contentType) {
		requireBucket();
		s3.putObject(request -> request.bucket(bucket).key(key).contentType(contentType), RequestBody.fromBytes(data));
	}

	@Override
	public void delete(String key) {
		requireBucket();
		s3.deleteObject(request -> request.bucket(bucket).key(key));
	}

	@Override
	public String publicUrl(String key) {
		return "https://%s.s3.%s.amazonaws.com/%s".formatted(bucket, region, key);
	}

	// バケット名がなくても、アプリは起動できる（画像を使うときに、失敗にする）
	private void requireBucket() {
		if (bucket.isBlank()) {
			throw new IllegalStateException("S3_BUCKET_NAME が設定されていません（.env を確認してください）");
		}
	}

	@PreDestroy
	void close() {
		s3.close();
	}

}
