package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.booktree.error.InvalidRequestException;
import com.booktree.error.NotFoundException;
import com.booktree.storage.ImageStorage;
import com.booktree.storage.StoredImage;

@ExtendWith(MockitoExtension.class)
class CoverServiceTests {

	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3 };

	private static final String OLD_KEY = "users/me/books/b1/old";

	@Mock
	private BookService books;

	@Mock
	private ImageStorage storage;

	@InjectMocks
	private CoverService service;

	// Verifies the image is stored under the owner's and book's path, and the returned book points to it.
	@Test
	void replaceCover_storesImageAndUpdatesBook() {
		givenBook(book(null));

		Book updated = service.replaceCover("b1", JPEG);

		assertThat(updated.imageKey()).startsWith("users/me/books/b1/");
		verify(storage).save(updated.imageKey(), JPEG, "image/jpeg");
		verify(books).replaceImageKey("b1", updated.imageKey());
		verifyNoMoreInteractions(storage);
	}

	// Verifies the old image gets a different key and is deleted only after the book points to the new one.
	@Test
	void replaceCover_deletesOldImageLast() {
		givenBook(book(OLD_KEY));

		Book updated = service.replaceCover("b1", JPEG);

		assertThat(updated.imageKey()).isNotEqualTo(OLD_KEY);
		InOrder inOrder = inOrder(storage, books);
		inOrder.verify(storage).save(updated.imageKey(), JPEG, "image/jpeg");
		inOrder.verify(books).replaceImageKey("b1", updated.imageKey());
		inOrder.verify(storage).delete(OLD_KEY);
	}

	// Verifies a file that isn't a supported image is refused before anything is stored or changed.
	@Test
	void replaceCover_rejectsUnsupportedFile() {
		assertThatExceptionOfType(InvalidRequestException.class)
				.isThrownBy(() -> service.replaceCover("b1", "<html>".getBytes()));
		verifyNoInteractions(storage, books);
	}

	// Verifies nothing is stored when the book isn't one of the user's books.
	@Test
	void replaceCover_storesNothing_whenBookIsNotMine() {
		given(books.findMyBook("other")).willThrow(new NotFoundException("no such book"));

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.replaceCover("other", JPEG));
		verifyNoInteractions(storage);
	}

	// Verifies the new image is cleaned up, and the old one kept, when the book can't be updated.
	@Test
	void replaceCover_deletesOnlyNewImage_whenBookUpdateFails() {
		given(books.findMyBook("b1")).willReturn(book(OLD_KEY));
		given(books.replaceImageKey(eq("b1"), anyString())).willThrow(new IllegalStateException("connection lost"));

		assertThatIllegalStateException().isThrownBy(() -> service.replaceCover("b1", JPEG));

		ArgumentCaptor<String> newKey = ArgumentCaptor.captor();
		verify(storage).save(newKey.capture(), any(), any());
		verify(storage).delete(newKey.getValue());
		verifyNoMoreInteractions(storage);
	}

	// Verifies a failure to delete the old image doesn't fail the request, because the new cover is in place.
	@Test
	void replaceCover_succeeds_whenOldImageCannotBeDeleted() {
		givenBook(book(OLD_KEY));
		willThrow(new IllegalStateException("storage is down")).given(storage).delete(OLD_KEY);

		assertThat(service.replaceCover("b1", JPEG).imageKey()).isNotEqualTo(OLD_KEY);
	}

	// Verifies removing a cover clears the book's image key and then deletes the image.
	@Test
	void removeCover_clearsKeyThenDeletesImage() {
		given(books.replaceImageKey("b1", null)).willReturn(book(OLD_KEY));

		service.removeCover("b1");

		InOrder inOrder = inOrder(storage, books);
		inOrder.verify(books).replaceImageKey("b1", null);
		inOrder.verify(storage).delete(OLD_KEY);
	}

	// Verifies removing the cover of a book without one succeeds and leaves storage alone.
	@Test
	void removeCover_doesNothingInStorage_whenThereIsNoCover() {
		given(books.replaceImageKey("b1", null)).willReturn(book(null));

		service.removeCover("b1");

		verifyNoInteractions(storage);
	}

	// Verifies the covers of deleted books are deleted together in one call.
	@Test
	void deleteCovers_deletesAllImages() {
		service.deleteCovers(new BooksDeleted(List.of("key-1", "key-2")));

		verify(storage).deleteAll(List.of("key-1", "key-2"));
	}

	// Verifies a storage failure isn't passed on, so deleting the books still succeeds.
	@Test
	void deleteCovers_doesNotThrow_whenStorageFails() {
		willThrow(new IllegalStateException("storage is down")).given(storage).deleteAll(any());

		assertThatNoException().isThrownBy(() -> service.deleteCovers(new BooksDeleted(List.of(OLD_KEY))));
	}

	// Verifies loadCover opens the image stored under the book's key.
	@Test
	void loadCover_returnsStoredImage() {
		StoredImage image = new StoredImage(InputStream.nullInputStream(), "image/png", 0);
		given(books.findMyBook("b1")).willReturn(book(OLD_KEY));
		given(storage.load(OLD_KEY)).willReturn(Optional.of(image));

		assertThat(service.loadCover("b1")).isSameAs(image);
	}

	// Verifies loadCover reports not found for a book without a cover, and for one whose file is missing.
	@Test
	void loadCover_throwsNotFound_whenThereIsNoImage() {
		given(books.findMyBook("b1")).willReturn(book(null), book(OLD_KEY));
		given(storage.load(OLD_KEY)).willReturn(Optional.empty());

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.loadCover("b1"));
		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.loadCover("b1"));
	}

	// Verifies loadCover never reads from storage when the book isn't one of the user's books.
	@Test
	void loadCover_readsNothing_whenBookIsNotMine() {
		given(books.findMyBook("other")).willThrow(new NotFoundException("no such book"));

		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.loadCover("other"));
		verifyNoInteractions(storage);
	}

	private void givenBook(Book book) {
		given(books.findMyBook(book.id())).willReturn(book);
		given(books.replaceImageKey(eq(book.id()), anyString())).willReturn(book);
	}

	private static Book book(String imageKey) {
		return new Book("b1", "me", "Title", "Author", imageKey, null, null, null);
	}

}
