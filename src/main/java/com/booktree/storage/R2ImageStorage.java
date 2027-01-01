package com.booktree.storage;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

/** Keeps images in a private Cloudflare R2 bucket. */
@Component
public class R2ImageStorage implements ImageStorage {

	/** The S3 API's limit for one delete request. */
	private static final int MAX_KEYS_PER_DELETE = 1000;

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

	@Override
	public void deleteAll(List<String> keys) {
		for (int start = 0; start < keys.size(); start += MAX_KEYS_PER_DELETE) {
			deleteBatch(keys.subList(start, Math.min(start + MAX_KEYS_PER_DELETE, keys.size())));
		}
	}

	private void deleteBatch(List<String> keys) {
		List<ObjectIdentifier> objects =
				keys.stream().map(key -> ObjectIdentifier.builder().key(key).build()).toList();
		// Quiet: the response lists only the keys that failed.
		DeleteObjectsResponse response = s3.deleteObjects(
				request -> request.bucket(bucket).delete(delete -> delete.objects(objects).quiet(true)));
		// The request succeeds even if some keys fail, so the failures have to be checked.
		if (response.hasErrors()) {
			throw new IllegalStateException("Images not deleted: " + response.errors());
		}
	}

}
