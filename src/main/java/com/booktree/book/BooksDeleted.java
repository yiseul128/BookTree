package com.booktree.book;

import java.util.List;
import java.util.Objects;

/**
 * Event published when books are deleted.
 *
 * @param imageKeys storage keys of the deleted books' covers; empty if none of them had one
 */
record BooksDeleted(List<String> imageKeys) {

	static BooksDeleted of(List<Book> books) {
		return new BooksDeleted(books.stream().map(Book::imageKey).filter(Objects::nonNull).toList());
	}

}
