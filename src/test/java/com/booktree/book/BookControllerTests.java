package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(BookController.class)
class BookControllerTests {

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private BookService service;

	// Verifies GET /api/books returns the service's books with their fields and parent links.
	@Test
	void listsBooksFromService() {
		given(service.findMyBooks()).willReturn(List.of(
				new Book("root", "me", "Root Book", "Author A", null, "memo", 4.5, null),
				new Book("child", "me", "Child Book", "Author B", null, null, null, "root")));

		var response = assertThat(mvc.get().uri("/api/books")).hasStatusOk().bodyJson();
		response.extractingPath("$[*].id").asArray().containsExactly("root", "child");
		response.extractingPath("$[0].title").isEqualTo("Root Book");
		response.extractingPath("$[0].rating").isEqualTo(4.5);
		response.extractingPath("$[1].parentId").isEqualTo("root");
	}

	// Verifies the response leaves out the owner ID and the image's storage key, which are internal.
	@Test
	void doesNotExposeOwnerOrImageKey() {
		given(service.findMyBooks()).willReturn(List.of(
				new Book("b1", "me", "Title", "Author", "users/me/books/b1/cover", null, null, null)));

		assertThat(mvc.get().uri("/api/books")).bodyJson().extractingPath("$[0]").asMap()
				.doesNotContainKeys("ownerId", "imageKey");
	}

}
