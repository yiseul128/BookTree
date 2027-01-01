package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.booktree.error.InvalidRequestException;
import com.booktree.error.NotFoundException;
import com.booktree.storage.StoredImage;

@WebMvcTest(CoverController.class)
class CoverControllerTests {

	private static final byte[] IMAGE = { 1, 2, 3 };

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private CoverService service;

	// Verifies GET returns the image's bytes and type, cacheable only by the owner's browser.
	@Test
	void load_returnsImage() {
		given(service.loadCover("b1"))
				.willReturn(new StoredImage(new ByteArrayInputStream(IMAGE), "image/webp", IMAGE.length));

		MvcTestResult result = mvc.get().uri("/api/books/b1/cover?v=abc").exchange();

		assertThat(result).hasStatusOk().hasContentType("image/webp")
				.hasHeader("Content-Length", "3")
				.hasHeader("X-Content-Type-Options", "nosniff");
		assertThat(result).body().isEqualTo(IMAGE);
		assertThat(result.getResponse().getHeader("Cache-Control")).contains("private").doesNotContain("public");
	}

	// Verifies GET returns 404 when the book has no cover or isn't the user's.
	@Test
	void load_returns404_whenThereIsNoCover() {
		given(service.loadCover("b1")).willThrow(new NotFoundException("no cover"));

		assertThat(mvc.get().uri("/api/books/b1/cover")).hasStatus(HttpStatus.NOT_FOUND)
				.bodyJson().extractingPath("$.detail").isEqualTo("no cover");
	}

	// Verifies PUT passes the uploaded bytes to the service and returns a cover URL with the new version.
	@Test
	void replace_returnsBookWithVersionedCoverUrl() {
		given(service.replaceCover("b1", IMAGE)).willReturn(
				new Book("b1", "me", "Title", "Author", "users/me/books/b1/abc", null, null, null));

		assertThat(upload("file")).hasStatusOk()
				.bodyJson().extractingPath("$.coverUrl").isEqualTo("/api/books/b1/cover?v=abc");
	}

	// Verifies PUT returns 400 with the service's message when the file isn't a supported image.
	@Test
	void replace_returns400_whenFileIsRefused() {
		given(service.replaceCover("b1", IMAGE)).willThrow(new InvalidRequestException("not an image"));

		assertThat(upload("file")).hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.detail").isEqualTo("not an image");
	}

	// Verifies PUT returns 400, and never calls the service, when the request has no "file" part.
	@Test
	void replace_returns400_whenFileIsMissing() {
		assertThat(upload("other")).hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(service);
	}

	// Verifies DELETE removes the cover and returns 204.
	@Test
	void remove_returns204() {
		assertThat(mvc.delete().uri("/api/books/b1/cover")).hasStatus(HttpStatus.NO_CONTENT);
		verify(service).removeCover("b1");
	}

	private MvcTestResult upload(String partName) {
		return mvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.PUT, "/api/books/b1/cover")
				.file(new MockMultipartFile(partName, "cover.webp", "image/webp", IMAGE)));
	}

}
