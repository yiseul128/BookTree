package com.booktree.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;

class R2ImageStorageTests {

	// Real default methods, so the builder-style calls reach the stubbed method that takes a request.
	private final S3Client s3 = mock(S3Client.class, CALLS_REAL_METHODS);

	private final R2ImageStorage storage =
			new R2ImageStorage(s3, new R2Properties("http://unused.invalid", "covers", "key", "secret"));

	// Verifies deleteAll sends at most 1,000 keys per request and covers every key, in order.
	@Test
	void deleteAll_splitsKeysIntoBatches() {
		givenDeleteResponse(DeleteObjectsResponse.builder().build());
		List<String> keys = IntStream.range(0, 2001).mapToObj(i -> "key-" + i).toList();

		storage.deleteAll(keys);

		ArgumentCaptor<DeleteObjectsRequest> requests = ArgumentCaptor.captor();
		verify(s3, times(3)).deleteObjects(requests.capture());
		assertThat(requests.getAllValues()).extracting(request -> request.delete().objects().size())
				.containsExactly(1000, 1000, 1);
		assertThat(requests.getAllValues()).flatExtracting(request -> request.delete().objects())
				.extracting(object -> object.key()).containsExactlyElementsOf(keys);
	}

	// Verifies deleteAll fails when the request succeeds but the response reports a key that wasn't deleted.
	@Test
	void deleteAll_throws_whenAKeyFails() {
		givenDeleteResponse(DeleteObjectsResponse.builder()
				.errors(error -> error.key("stuck").code("InternalError")).build());

		assertThatIllegalStateException().isThrownBy(() -> storage.deleteAll(List.of("stuck")))
				.withMessageContaining("stuck");
	}

	private void givenDeleteResponse(DeleteObjectsResponse response) {
		doReturn(response).when(s3).deleteObjects(any(DeleteObjectsRequest.class));
	}

}
