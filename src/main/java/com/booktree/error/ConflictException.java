package com.booktree.error;

/**
 * The request would break a rule of the tree, such as having only one root. Returned as 409; the
 * message is shown to the user.
 */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
