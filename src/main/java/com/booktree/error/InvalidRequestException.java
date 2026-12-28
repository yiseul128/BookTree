package com.booktree.error;

/** The request can't be carried out as sent. Returned as 400; the message is shown to the user. */
public class InvalidRequestException extends RuntimeException {

	public InvalidRequestException(String message) {
		super(message);
	}

}
