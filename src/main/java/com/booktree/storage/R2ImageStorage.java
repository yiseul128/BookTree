package com.booktree.storage;

import java.util.Optional;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/** Keeps images in a private Cloudflare R2 bucket. */
@Component
public class R2ImageStorage implements ImageStorage {

	private final S3Client s3;

	private final String bucket;

	public R2ImageStorage(S3Client s3, R2Properties properties) {
		this.s3 = s3;
		this.bucket = properties.bucket();
	}

	@Override
	public void save(String key, byte[] content, String contentType) {
		s3.putObject(request -> request.bucket(bucket).key(key).contentType(contentType),
				RequestBody.fromBytes(content));
	}

	@Override
	public Optional<StoredImage> load(String key) {
		try {
			ResponseInputStream<GetObjectResponse> content =
					s3.getObject(request -> request.bucket(bucket).key(key));
			GetObjectResponse metadata = content.response();
			return Optional.of(new StoredImage(content, metadata.contentType(), metadata.contentLength()));
		}
		catch (NoSuchKeyException missing) {
			return Optional.empty();
		}
	}

	@Override
	public void delete(String key) {
		s3.deleteObject(request -> request.bucket(bucket).key(key));
	}

}
