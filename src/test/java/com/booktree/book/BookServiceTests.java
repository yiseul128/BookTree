package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import com.booktree.error.ConflictException;
import com.booktree.error.NotFoundException;
import com.booktree.user.CurrentUser;

@ExtendWith(MockitoExtension.class)
class BookServiceTests {

	private static final String ME = "user-1";

	private static final BookDetails DUNE = new BookDetails("Dune", "Frank Herbert", "Sand.", 4.5);

	@Mock
	private BookRepository repository;

	@Mock
	private CurrentUser currentUser;

	@InjectMocks
	private BookService service;

	@BeforeEach
	void signIn() {
		given(currentUser.id()).willReturn(ME);
	}

	// Verifies findMyBooks asks the repository only for the current user's books and returns them.
	@Test
	void findMyBooksQueriesByCurrentUserId() {
		Book book = book("b1", null);
		given(repository.findAllByOwnerId(ME)).willReturn(List.of(book));

		assertThat(service.findMyBooks()).containsExactly(book);
		verify(repository).findAllByOwnerId(ME);
	}

	// Verifies addBook without a parent saves a root owned by the current user with all its details.
	@Test
	void addBook_savesRoot_whenNoParentGiven() {
		given(repository.save(any())).will(returnsFirstArg());

		Book added = service.addBook(DUNE, null);

		assertThat(added).isEqualTo(
				new Book(added.id(), ME, "Dune", "Frank Herbert", null, "Sand.", 4.5, null));
	}

	// Verifies addBook reports a conflict when the database refuses a second root.
	@Test
	void addBook_throwsConflict_whenTreeAlreadyHasRoot() {
		given(repository.save(any())).willThrow(new DuplicateKeyException("one_root_per_owner"));

		assertThatExceptionOfType(ConflictException.class).isThrownBy(() -> service.addBook(DUNE, null));
	}

	// Verifies addBook links the new book to the parent's stored ID, even if the request's letter case differs.
	@Test
	void addBook_savesChildUnderParent() {
		given(repository.findByIdAndOwnerId("ABC", ME)).willReturn(Optional.of(book("abc", null)));
		given(repository.save(any())).will(returnsFirstArg());

		assertThat(service.addBook(DUNE, "ABC").parentId()).isEqualTo("abc");
	}

	// Verifies addBook saves nothing and reports not found when the parent isn't one of the user's books.
	@Test
	void addBook_throwsNotFound_whenParentIsNotMine() {
		given(repository.findByIdAndOwnerId("other", ME)).willReturn(Optional.empty());

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.addBook(DUNE, "other"));
		verify(repository, never()).save(any());
	}

	// Verifies updateBook replaces the details, clears memo and rating, and keeps the cover and parent.
	@Test
	void updateBook_replacesOnlyDetails() {
		Book existing = new Book("b1", ME, "Old", "Old", "cover-key", "old memo", 2.0, "parent");
		given(repository.findByIdAndOwnerId("b1", ME)).willReturn(Optional.of(existing));
		given(repository.save(any())).will(returnsFirstArg());

		Book updated = service.updateBook("b1", new BookDetails("New", "Writer", null, null));

		assertThat(updated).isEqualTo(new Book("b1", ME, "New", "Writer", "cover-key", null, null, "parent"));
	}

	// Verifies updateBook saves nothing and reports not found when the book isn't one of the user's books.
	@Test
	void updateBook_throwsNotFound_whenBookIsNotMine() {
		given(repository.findByIdAndOwnerId("other", ME)).willReturn(Optional.empty());

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.updateBook("other", DUNE));
		verify(repository, never()).save(any());
	}

	private static Book book(String id, String parentId) {
		return new Book(id, ME, "Title " + id, "Author", null, null, null, parentId);
	}

}
