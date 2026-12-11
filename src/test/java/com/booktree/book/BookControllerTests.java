package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
class BookControllerTests {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private BookRepository repository;

	@Test
	void listsTheSampleTree() {
		var response = assertThat(mvc.get().uri("/api/books")).hasStatusOk().bodyJson();
		response.extractingPath("$.length()").isEqualTo(SampleBooks.books().size());
		response.extractingPath("$[?(@.parentId == null)].id").asArray().containsExactly("sample-hobbit");
	}

	@Test
	void doesNotExposeOwner() {
		assertThat(mvc.get().uri("/api/books")).bodyJson().extractingPath("$[0]").asMap()
				.doesNotContainKey("ownerId");
	}

	@Test
	void doesNotReturnOtherUsersBooks() {
		repository.save(new Book("someone-elses-book", "another-user", "Secret Diary", "Someone Else",
				null, null, null, null));

		assertThat(mvc.get().uri("/api/books")).bodyJson()
				.extractingPath("$[?(@.id == 'someone-elses-book')]").asArray().isEmpty();
	}

	@Test
	void sampleCoverIsServed() {
		assertThat(mvc.get().uri("/sample-covers/hobbit.svg")).hasStatusOk();
	}

}
