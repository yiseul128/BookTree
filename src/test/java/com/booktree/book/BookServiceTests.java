package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;

import com.booktree.error.ConflictException;
import com.booktree.error.InvalidRequestException;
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

	@Mock
	private ApplicationEventPublisher events;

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

	// Verifies replaceImageKey changes only the saved book's cover and returns the book with its old cover.
	@Test
	void replaceImageKey_savesNewKeyAndReturnsPreviousBook() {
		Book existing = new Book("b1", ME, "Title", "Author", "old-key", "memo", 2.0, "parent");
		given(repository.findByIdAndOwnerId("b1", ME)).willReturn(Optional.of(existing));

		assertThat(service.replaceImageKey("b1", "new-key")).isEqualTo(existing);
		verify(repository).save(new Book("b1", ME, "Title", "Author", "new-key", "memo", 2.0, "parent"));
	}

	// Verifies moveBook changes only the moved book's parent, using the parent's stored ID.
	@Test
	void moveBook_savesBookUnderNewParent() {
		givenBooks(book("root", null), book("a", "root"), book("b", "root"));
		given(repository.findByIdAndOwnerId("B", ME)).willReturn(Optional.of(book("b", "root")));
		given(repository.save(any())).will(returnsFirstArg());

		assertThat(service.moveBook("a", "B")).isEqualTo(book("a", "b"));
	}

	// Verifies moveBook refuses to move the root and saves nothing.
	@Test
	void moveBook_throwsConflict_whenBookIsRoot() {
		givenBooks(book("root", null), book("a", "root"));

		assertThatExceptionOfType(ConflictException.class).isThrownBy(() -> service.moveBook("root", "a"));
		verify(repository, never()).save(any());
	}

	// Verifies moveBook refuses the book itself, its child or its grandchild as the new parent.
	@ParameterizedTest
	@ValueSource(strings = { "a", "child", "grandchild" })
	void moveBook_throwsConflict_whenNewParentIsInOwnBranch(String newParentId) {
		givenBooks(book("a", "root"), book("child", "a"), book("grandchild", "child"));

		assertThatExceptionOfType(ConflictException.class).isThrownBy(() -> service.moveBook("a", newParentId));
		verify(repository, never()).save(any());
	}

	// Verifies moveBook reports not found, and saves nothing, when either book isn't one of the user's.
	@Test
	void moveBook_throwsNotFound_whenEitherBookIsNotMine() {
		givenBooks(book("a", "root"));

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.moveBook("a", "other"));
		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.moveBook("other", "a"));
		verify(repository, never()).save(any());
	}

	// Verifies deleting a childless book removes just that book and moves nothing.
	@Test
	void deleteBookKeepingBranch_deletesBook_whenItHasNoChildren() {
		givenBookWithChildren(book("b1", "parent"));

		service.deleteBookKeepingBranch("b1", null);

		verify(repository).deleteAllByOwnerIdAndIdIn(ME, List.of("b1"));
		verify(repository, never()).save(any());
	}

	// Verifies an only child takes the deleted book's place without being named as the successor.
	@Test
	void deleteBookKeepingBranch_promotesOnlyChild() {
		givenBookWithChildren(book("b1", "parent"), book("c1", "b1"));

		service.deleteBookKeepingBranch("b1", null);

		verify(repository).deleteAllByOwnerIdAndIdIn(ME, List.of("b1"));
		verify(repository).save(book("c1", "parent"));
	}

	// Verifies the chosen child becomes the root when the root is deleted, and its siblings move under it.
	@Test
	void deleteBookKeepingBranch_movesSiblingsUnderChosenChild() {
		givenBookWithChildren(book("root", null), book("c1", "root"), book("c2", "root"), book("c3", "root"));

		service.deleteBookKeepingBranch("root", "c2");

		verify(repository).deleteAllByOwnerIdAndIdIn(ME, List.of("root"));
		verify(repository).save(book("c2", null));
		verify(repository).save(book("c1", "c2"));
		verify(repository).save(book("c3", "c2"));
	}

	// Verifies nothing changes when the successor is not a child, or is missing with several children.
	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "b1", "parent", "unrelated" })
	void deleteBookKeepingBranch_rejectsInvalidSuccessor(String successorId) {
		givenBookWithChildren(book("b1", "parent"), book("c1", "b1"), book("c2", "b1"));

		assertThatExceptionOfType(InvalidRequestException.class)
				.isThrownBy(() -> service.deleteBookKeepingBranch("b1", successorId));
		verify(repository, never()).deleteAllByOwnerIdAndIdIn(any(), any());
		verify(repository, never()).save(any());
	}

	// Verifies deleteBranch deletes the book and every level below it, but not its parent or siblings.
	@Test
	void deleteBranch_deletesBookAndAllDescendants() {
		Book top = book("top", "root");
		given(repository.findByIdAndOwnerId("top", ME)).willReturn(Optional.of(top));
		given(repository.findAllByOwnerId(ME)).willReturn(List.of(
				book("root", null), top, book("sibling", "root"), book("child", "top"),
				book("grandchild", "child"), book("nephew", "sibling")));

		service.deleteBranch("top");

		verify(repository).deleteAllByOwnerIdAndIdIn(ME, List.of("top", "child", "grandchild"));
	}

	// Verifies keeping the branch announces only the deleted book's cover, not its child's.
	@Test
	void deleteBookKeepingBranch_announcesOnlyDeletedCover() {
		givenBookWithChildren(book("b1", "parent").withImageKey("key-b1"),
				book("c1", "b1").withImageKey("key-c1"));

		service.deleteBookKeepingBranch("b1", null);

		verify(events).publishEvent(new BooksDeleted(List.of("key-b1")));
	}

	// Verifies deleting a branch announces the covers of all its books, skipping the books without one.
	@Test
	void deleteBranch_announcesCoversOfWholeBranch() {
		Book top = book("top", "root").withImageKey("key-top");
		given(repository.findByIdAndOwnerId("top", ME)).willReturn(Optional.of(top));
		given(repository.findAllByOwnerId(ME)).willReturn(List.of(
				book("root", null).withImageKey("key-root"), top, book("child", "top"),
				book("grandchild", "child").withImageKey("key-grandchild")));

		service.deleteBranch("top");

		verify(events).publishEvent(new BooksDeleted(List.of("key-top", "key-grandchild")));
	}

	// Verifies both ways of deleting report not found, and delete nothing, for a book that isn't the user's.
	@Test
	void delete_throwsNotFound_whenBookIsNotMine() {
		given(repository.findByIdAndOwnerId("other", ME)).willReturn(Optional.empty());

		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.deleteBookKeepingBranch("other", null));
		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.deleteBranch("other"));
		verify(repository, never()).deleteAllByOwnerIdAndIdIn(any(), any());
	}

	/** Any other ID is not found. Lenient, because a move may be refused before every book is read. */
	private void givenBooks(Book... books) {
		for (Book book : books) {
			lenient().when(repository.findByIdAndOwnerId(book.id(), ME)).thenReturn(Optional.of(book));
		}
	}

	private void givenBookWithChildren(Book book, Book... children) {
		given(repository.findByIdAndOwnerId(book.id(), ME)).willReturn(Optional.of(book));
		given(repository.findAllByOwnerIdAndParentId(ME, book.id())).willReturn(List.of(children));
	}

	private static Book book(String id, String parentId) {
		return new Book(id, ME, "Title " + id, "Author", null, null, null, parentId);
	}

}
