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
		return new BookResponse(book.id(), book.title(), book.author(), coverUrl(book),
				book.memo(), book.rating(), book.parentId());
	}

	private static String coverUrl(Book book) {
		String imageKey = book.imageKey();
		if (imageKey == null) {
			return null;
		}
		// The key's last part is new for every upload, so browsers don't show a replaced cover from their cache.
		String version = imageKey.substring(imageKey.lastIndexOf('/') + 1);
		return "/api/books/%s/cover?v=%s".formatted(book.id(), version);
	}

}
