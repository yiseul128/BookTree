package com.booktree.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs {@link R2ImageStorage}, with the client the app uses, against S3Mock in a Docker container.
 * S3Mock imitates the S3 API but accepts any credentials. Never touches the real bucket.
 */
@Testcontainers
class R2ImageStorageIT {

	private static final String BUCKET = "covers-test";

	private static final String KEY = "users/me/books/b1/cover";

	private static final int HTTP_PORT = 9090;

	@Container
	static final GenericContainer<?> s3Mock = new GenericContainer<>("adobe/s3mock:5.2.3")
			.withEnv("COM_ADOBE_TESTING_S3MOCK_STORE_INITIAL_BUCKETS", BUCKET)
			.withExposedPorts(HTTP_PORT)
			.waitingFor(Wait.forHttp("/favicon.ico").forPort(HTTP_PORT));

	private static R2ImageStorage storage;

	@BeforeAll
	static void connect() {
		String endpoint = "http://%s:%d".formatted(s3Mock.getHost(), s3Mock.getMappedPort(HTTP_PORT));
		R2Properties properties = new R2Properties(endpoint, BUCKET, "any-key", "any-secret");
		storage = new R2ImageStorage(new R2Config().s3Client(properties), properties);
	}

	// Verifies a saved image is read back with the same bytes, type and size.
	@Test
	void load_returnsSavedImage() throws IOException {
		byte[] content = { 1, 2, 3, 4 };
		storage.save(KEY, content, "image/png");

		StoredImage loaded = storage.load(KEY).orElseThrow();

		try (InputStream stream = loaded.content()) {
			assertThat(stream.readAllBytes()).isEqualTo(content);
		}
		assertThat(loaded.contentType()).isEqualTo("image/png");
		assertThat(loaded.contentLength()).isEqualTo(4);
	}

	// Verifies a deleted image is gone, and loading a missing key returns empty instead of failing.
	@Test
	void delete_removesImage() {
		storage.save("to-delete", new byte[] { 1 }, "image/png");

		storage.delete("to-delete");

		assertThat(storage.load("to-delete")).isEmpty();
	}

	// Verifies deleteAll removes the given images in one call, ignores missing keys and leaves other images.
	@Test
	void deleteAll_removesOnlyGivenImages() {
		for (String key : List.of("first", "second", "other")) {
			storage.save(key, new byte[] { 1 }, "image/png");
		}

		storage.deleteAll(List.of("first", "never-saved", "second"));

		assertThat(storage.load("first")).isEmpty();
		assertThat(storage.load("second")).isEmpty();
		assertThat(storage.load("other")).isPresent();
	}

	// Verifies deleting a key that doesn't exist is not an error.
	@Test
	void delete_ignoresMissingImage() {
		assertThatNoException().isThrownBy(() -> storage.delete("never-saved"));
	}

}
