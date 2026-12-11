package com.booktree.user;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * A fixed user for local development, before sign-in exists. Active only in the {@code local}
 * profile: in any other profile there is no {@link CurrentUser} bean and the app won't start
 * until real sign-in is configured.
 */
@Component
@Profile("local")
public class PlaceholderCurrentUser implements CurrentUser {

	public static final String ID = "local-placeholder-user";

	@Override
	public String id() {
		return ID;
	}

}
