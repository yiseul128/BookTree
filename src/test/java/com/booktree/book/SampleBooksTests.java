package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class SampleBooksTests {

	private final List<Book> books = SampleBooks.books();

	// Verifies the sample data forms a single tree with exactly one root book.
	@Test
	void hasExactlyOneRoot() {
		assertThat(books).filteredOn(Book::isRoot).hasSize(1);
	}

	// Verifies every non-root sample book points at a parent that is also in the sample set.
	@Test
	void everyParentExists() {
		Set<String> ids = books.stream().map(Book::id).collect(Collectors.toSet());
		assertThat(books).filteredOn(book -> !book.isRoot())
				.allSatisfy(book -> assertThat(ids).contains(book.parentId()));
	}

	// Verifies no two sample books share an ID, which would overwrite one another on save.
	@Test
	void idsAreUnique() {
		assertThat(books).extracting(Book::id).doesNotHaveDuplicates();
	}

	// Verifies the samples include books both with and without a cover, so both cases can be viewed.
	@Test
	void coversBothCaseWithAndWithoutCover() {
		assertThat(books).anyMatch(book -> book.coverUrl() != null);
		assertThat(books).anyMatch(book -> book.coverUrl() == null);
	}

	// Verifies running the seeder saves every sample book to the repository.
	@Test
	void runSavesEverySampleBook() {
		BookRepository repository = mock(BookRepository.class);

		new SampleBooks(repository).run(new DefaultApplicationArguments());

		books.forEach(book -> verify(repository).save(book));
	}

}
