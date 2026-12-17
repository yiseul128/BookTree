package com.booktree.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.util.StringUtils;

/**
 * Stops startup with a clear message when no MongoDB connection string is configured.
 *
 * Without this check, Spring passes the unresolved text {@code ${MONGODB_URI}} to the MongoDB
 * driver, which fails deep in a stack trace with "The connection string is invalid".
 * Registered in {@code META-INF/spring.factories}; it runs after {@code .env} and the
 * environment variables have been loaded.
 */
public class MongoUriCheck implements EnvironmentPostProcessor {

	static final String URI_PROPERTY = "spring.mongodb.uri";

	static final String MISSING_URI_MESSAGE = "MONGODB_URI is not set. Copy .env.example to .env in"
			+ " the project root and set MONGODB_URI to the Atlas connection string, or set it as an"
			+ " environment variable. See README.md.";

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if (!StringUtils.hasText(resolveUri(environment))) {
			throw new IllegalStateException(MISSING_URI_MESSAGE);
		}
	}

	private static String resolveUri(ConfigurableEnvironment environment) {
		try {
			return environment.getProperty(URI_PROPERTY);
		}
		catch (IllegalArgumentException unresolvedPlaceholder) {
			// ${MONGODB_URI} has no value anywhere.
			return null;
		}
	}

}
