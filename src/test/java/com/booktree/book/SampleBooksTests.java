package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class SampleBooksTests {

	private final List<Book> books = SampleBooks.books();

	@Test
	void hasExactlyOneRoot() {
		assertThat(books).filteredOn(Book::isRoot).hasSize(1);
	}

	@Test
	void everyParentExists() {
		Set<String> ids = books.stream().map(Book::id).collect(Collectors.toSet());
		assertThat(books).filteredOn(book -> !book.isRoot())
				.allSatisfy(book -> assertThat(ids).contains(book.parentId()));
	}

	@Test
	void idsAreUnique() {
		assertThat(books).extracting(Book::id).doesNotHaveDuplicates();
	}

	@Test
	void coversBothCaseWithAndWithoutCover() {
		assertThat(books).anyMatch(book -> book.coverUrl() != null);
		assertThat(books).anyMatch(book -> book.coverUrl() == null);
	}

}
