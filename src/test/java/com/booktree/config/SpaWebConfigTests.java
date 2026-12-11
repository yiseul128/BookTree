package com.booktree.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Uses the test copy of {@code static/index.html} in {@code src/test/resources}, so these tests
 * don't depend on the frontend having been built.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SpaWebConfigTests {

	private static final String TEST_INDEX_TITLE = "BookTree test index";

	@Autowired
	private MockMvcTester mvc;

	@Test
	void rootForwardsToIndex() {
		// Spring Boot's welcome-page handling forwards "/" to index.html; MockMvc doesn't follow forwards.
		assertThat(mvc.get().uri("/")).hasStatusOk().hasForwardedUrl("index.html");
	}

	@Test
	void frontendRouteServesIndex() {
		assertThat(mvc.get().uri("/books/42")).hasStatusOk().bodyText().contains(TEST_INDEX_TITLE);
	}

	@Test
	void unknownApiPathIsNotFound() {
		assertThat(mvc.get().uri("/api/does-not-exist")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void missingFileIsNotFound() {
		assertThat(mvc.get().uri("/assets/missing.js")).hasStatus(HttpStatus.NOT_FOUND);
	}

}
