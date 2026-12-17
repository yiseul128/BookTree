package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import com.booktree.user.PlaceholderCurrentUser;

class SampleBooksTests {

	private final List<Book> books = SampleBooks.books();

	// Verifies the sample data forms a single tree with exactly one root book.
	@Test
	void hasExactlyOneRoot() {
		assertThat(books).filteredOn(Book::isRoot).hasSize(1);
	}

	// Verifies every book's parent appears earlier in the list, so parents are saved before children.
	@Test
	void everyParentComesBeforeItsChildren() {
		Set<String> seen = new HashSet<>();
		for (Book book : books) {
			if (!book.isRoot()) {
				assertThat(seen).as("parent of %s", book.title()).contains(book.parentId());
			}
			seen.add(book.id());
		}
	}

	// Verifies every sample book gets a distinct MongoDB ObjectId, so saves don't overwrite each other.
	@Test
	void idsAreUniqueObjectIds() {
		assertThat(books).extracting(Book::id).doesNotHaveDuplicates().allMatch(ObjectId::isValid);
	}

	// Verifies all sample books belong to the local placeholder user.
	@Test
	void allBooksBelongToPlaceholderUser() {
		assertThat(books).extracting(Book::ownerId).containsOnly(PlaceholderCurrentUser.ID);
	}

	// Verifies running the seeder saves every sample book when the placeholder user's tree is empty.
	@Test
	void run_savesEverySampleBook_whenTreeIsEmpty() {
		BookRepository repository = mock(BookRepository.class);
		given(repository.existsByOwnerId(PlaceholderCurrentUser.ID)).willReturn(false);

		new SampleBooks(repository).run(new DefaultApplicationArguments());

		verify(repository, times(books.size())).save(any(Book.class));
	}

	// Verifies running the seeder saves nothing when the placeholder user already has books.
	@Test
	void run_savesNothing_whenTreeAlreadyHasBooks() {
		BookRepository repository = mock(BookRepository.class);
		given(repository.existsByOwnerId(PlaceholderCurrentUser.ID)).willReturn(true);

		new SampleBooks(repository).run(new DefaultApplicationArguments());

		verify(repository, never()).save(any(Book.class));
	}

}
