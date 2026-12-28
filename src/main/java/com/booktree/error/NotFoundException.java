package com.booktree.error;

/**
 * Something doesn't exist, or belongs to another user. Returned as 404; the message is shown to
 * the user.
 */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}

}
