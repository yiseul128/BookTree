package com.booktree.book;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import com.booktree.error.InvalidRequestException;
import com.booktree.error.NotFoundException;
import com.booktree.storage.ImageStorage;
import com.booktree.storage.StoredImage;

/**
 * Cover images of the current user's books.
 *
 * Every upload gets a new storage key, and the old file is deleted only after the book points to
 * the new one. If a step fails, the book still has a working cover, and at worst an unused file is
 * left in storage.
 */
@Service
public class CoverService {

	private static final Logger log = LoggerFactory.getLogger(CoverService.class);

	private final BookService books;

	private final ImageStorage storage;

	public CoverService(BookService books, ImageStorage storage) {
		this.books = books;
		this.storage = storage;
	}

	/**
	 * Sets a book's cover, replacing any existing one.
	 *
	 * @return the book with its new cover
	 * @throws InvalidRequestException if the file isn't a supported image
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	public Book replaceCover(String bookId, byte[] image) {
		ImageType type = ImageType.detect(image)
				.orElseThrow(() -> new InvalidRequestException("The cover must be a JPEG, PNG or WebP image."));
		Book book = books.findMyBook(bookId);

		String newKey = newImageKey(book);
		storage.save(newKey, image, type.contentType());
		Book previous = pointToNewImage(book, newKey);
		deleteUnusedImage(previous.imageKey());
		return previous.withImageKey(newKey);
	}

	/**
	 * Removes a book's cover. Does nothing if it has none.
	 *
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	public void removeCover(String bookId) {
		Book previous = books.replaceImageKey(bookId, null);
		deleteUnusedImage(previous.imageKey());
	}

	/**
	 * Opens a book's cover for reading. The caller closes it.
	 *
	 * @throws NotFoundException if it isn't one of the user's books, or has no cover
	 */
	public StoredImage loadCover(String bookId) {
		String imageKey = books.findMyBook(bookId).imageKey();
		if (imageKey == null) {
			throw noCover();
		}
		return storage.load(imageKey).orElseThrow(CoverService::noCover);
	}

	/**
	 * Deletes the covers of deleted books. Runs only after the deletion is committed, so a book that
	 * is still there never loses its cover. A failure is only logged, because the books are gone and
	 * the files just waste storage.
	 */
	@TransactionalEventListener
	void deleteCovers(BooksDeleted event) {
		try {
			storage.deleteAll(event.imageKeys());
		}
		catch (RuntimeException exception) {
			log.warn("Couldn't delete all covers of deleted books: {}", event.imageKeys(), exception);
		}
	}

	private Book pointToNewImage(Book book, String newKey) {
		try {
			return books.replaceImageKey(book.id(), newKey);
		}
		catch (RuntimeException notSaved) {
			deleteUnusedImage(newKey);
			throw notSaved;
		}
	}

	/** A failure is only logged: the book is already correct, and the file just wastes storage. */
	private void deleteUnusedImage(String imageKey) {
		if (imageKey == null) {
			return;
		}
		try {
			storage.delete(imageKey);
		}
		catch (RuntimeException exception) {
			log.warn("Couldn't delete unused image {}", imageKey, exception);
		}
	}

	private static String newImageKey(Book book) {
		return "users/%s/books/%s/%s".formatted(book.ownerId(), book.id(), UUID.randomUUID());
	}

	private static NotFoundException noCover() {
		return new NotFoundException("This book has no cover image.");
	}

}
