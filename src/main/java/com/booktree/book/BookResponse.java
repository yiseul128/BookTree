package com.booktree.book;

/**
 * A book as returned by the API. The owner is left out: the API only ever returns the current
 * user's books.
 */
public record BookResponse(
		String id,
		String title,
		String author,
		String coverUrl,
		String memo,
		Double rating,
		String parentId) {

	static BookResponse from(Book book) {
		return new BookResponse(book.id(), book.title(), book.author(), book.coverUrl(),
				book.memo(), book.rating(), book.parentId());
	}

}
