package com.booktree.book;

import java.util.Objects;

/**
 * A book in a user's reading tree.
 *
 * @param id unique ID
 * @param ownerId the user the book belongs to
 * @param title required
 * @param author required
 * @param coverUrl URL of the cover image, or {@code null} if there is none
 * @param memo the reader's thoughts, or {@code null}
 * @param rating 0.5 to 5 in half-star steps, or {@code null} if not rated
 * @param parentId the parent book's ID, or {@code null} for the root of the tree
 */
public record Book(
		String id,
		String ownerId,
		String title,
		String author,
		String coverUrl,
		String memo,
		Double rating,
		String parentId) {

	public static final double MIN_RATING = 0.5;
	public static final double MAX_RATING = 5.0;

	public Book {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(ownerId, "ownerId");
		requireText(title, "title");
		requireText(author, "author");
		if (rating != null && !isValidRating(rating)) {
			throw new IllegalArgumentException(
					"rating must be between 0.5 and 5 in steps of 0.5, but was " + rating);
		}
	}

	public boolean isRoot() {
		return parentId == null;
	}

	static boolean isValidRating(double rating) {
		return rating >= MIN_RATING && rating <= MAX_RATING && rating * 2 == Math.rint(rating * 2);
	}

	private static void requireText(String value, String name) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(name + " is required");
		}
	}

}
