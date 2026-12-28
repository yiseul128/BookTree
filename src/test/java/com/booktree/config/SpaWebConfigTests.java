package com.booktree.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.booktree.book.BookRepository;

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

	// Tests run without MongoDB, so the repository and the connection factory are mocks.
	@MockitoBean
	private BookRepository bookRepository;

	@MockitoBean
	private MongoDatabaseFactory mongoDatabaseFactory;

	// Verifies a request for the site root is forwarded to the React index page.
	@Test
	void rootForwardsToIndex() {
		// Spring Boot's welcome-page handling forwards "/" to index.html; MockMvc doesn't follow forwards.
		assertThat(mvc.get().uri("/")).hasStatusOk().hasForwardedUrl("index.html");
	}

	// Verifies a React route that is not a real file falls back to index.html.
	@Test
	void frontendRouteServesIndex() {
		assertThat(mvc.get().uri("/books/42")).hasStatusOk().bodyText().contains(TEST_INDEX_TITLE);
	}

	// Verifies an unknown API path returns 404 instead of falling back to index.html.
	@Test
	void unknownApiPathIsNotFound() {
		assertThat(mvc.get().uri("/api/does-not-exist")).hasStatus(HttpStatus.NOT_FOUND);
	}

	// Verifies a missing file such as a script returns 404 instead of falling back to index.html.
	@Test
	void missingFileIsNotFound() {
		assertThat(mvc.get().uri("/assets/missing.js")).hasStatus(HttpStatus.NOT_FOUND);
	}

	// Verifies an existing static file is served as-is when requested by its own path.
	@Test
	void existingStaticFileIsServed() {
		assertThat(mvc.get().uri("/index.html")).hasStatusOk().bodyText().contains(TEST_INDEX_TITLE);
	}

}
