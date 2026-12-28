package com.booktree.book;

import jakarta.validation.constraints.NotBlank;

/**
 * The details of a book that the user types in, and the request body for editing a book.
 * Surrounding spaces are removed, and a blank memo counts as no memo.
 *
 * @param memo {@code null} for none
 * @param rating 0.5 to 5 in half-star steps, or {@code null} if not rated
 */
public record BookDetails(
		@NotBlank(message = "Title is required") String title,
		@NotBlank(message = "Author is required") String author,
		String memo,
		@HalfStarRating Double rating) {

	public BookDetails {
		title = strip(title);
		author = strip(author);
		memo = memo == null || memo.isBlank() ? null : memo.strip();
	}

	static String strip(String value) {
		return value == null ? null : value.strip();
	}

}
