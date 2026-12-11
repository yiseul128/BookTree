package com.booktree.user;

/**
 * The user the current request acts for. All book data access is scoped to this user's ID.
 *
 * <p>During local development a fixed placeholder user is used ({@link PlaceholderCurrentUser}).
 * Google sign-in will provide the real implementation before deployment.
 */
public interface CurrentUser {

	String id();

}
