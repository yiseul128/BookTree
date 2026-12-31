package com.booktree.book;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for moving a book.
 *
 * @param parentId the book to move it under
 */
public record MoveBookRequest(@NotBlank(message = "The new parent is required") String parentId) {
}
