package com.booktree.config;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class MongoUriCheckTests {

	private final MongoUriCheck check = new MongoUriCheck();

	// Verifies startup stops with the setup instructions when MONGODB_URI has no value anywhere.
	@Test
	void failsWithClearMessage_whenMongodbUriIsMissing() {
		var environment = new MockEnvironment()
				.withProperty(MongoUriCheck.URI_PROPERTY, "${MONGODB_URI}");

		assertThatIllegalStateException()
				.isThrownBy(() -> check.postProcessEnvironment(environment, null))
				.withMessage(MongoUriCheck.MISSING_URI_MESSAGE);
	}

	// Verifies startup stops when MONGODB_URI is present but blank, for example an empty line in .env.
	@Test
	void fails_whenMongodbUriIsBlank() {
		var environment = new MockEnvironment()
				.withProperty(MongoUriCheck.URI_PROPERTY, "${MONGODB_URI}")
				.withProperty("MONGODB_URI", " ");

		assertThatIllegalStateException()
				.isThrownBy(() -> check.postProcessEnvironment(environment, null))
				.withMessage(MongoUriCheck.MISSING_URI_MESSAGE);
	}

	// Verifies startup continues when MONGODB_URI provides a connection string.
	@Test
	void passes_whenMongodbUriIsSet() {
		var environment = new MockEnvironment()
				.withProperty(MongoUriCheck.URI_PROPERTY, "${MONGODB_URI}")
				.withProperty("MONGODB_URI", "mongodb+srv://user:secret@cluster.example.net/booktree-dev");

		assertThatNoException().isThrownBy(() -> check.postProcessEnvironment(environment, null));
	}

}
