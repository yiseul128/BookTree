package com.booktree.book;

/**
 * A book as returned by the API. The owner is left out: the API only ever returns the current
 * user's books.
 *
 * @param coverUrl where the browser loads the cover image, or {@code null} if there is none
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
		// Always null until covers are served from image storage (#18).
		String coverUrl = null;
		return new BookResponse(book.id(), book.title(), book.author(), coverUrl,
				book.memo(), book.rating(), book.parentId());
	}

}
