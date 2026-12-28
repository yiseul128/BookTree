package com.booktree.book;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for adding a book.
 *
 * @param parentId the book to branch off, or {@code null} to start the tree with its root
 */
public record CreateBookRequest(
		@NotBlank(message = "Title is required") String title,
		@NotBlank(message = "Author is required") String author,
		String memo,
		@HalfStarRating Double rating,
		String parentId) {

	// Stripped before validation, so text made only of Unicode spaces is caught as blank too.
	public CreateBookRequest {
		title = BookDetails.strip(title);
		author = BookDetails.strip(author);
	}

	BookDetails details() {
		return new BookDetails(title, author, memo, rating);
	}

}
