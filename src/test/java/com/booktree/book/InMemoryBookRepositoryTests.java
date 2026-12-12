package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InMemoryBookRepositoryTests {

	private final InMemoryBookRepository repository = new InMemoryBookRepository();

	// Verifies findAllByOwnerId filters out other owners' books and keeps the order they were saved in.
	@Test
	void returnsOnlyTheOwnersBooksInSaveOrder() {
		repository.save(book("c", "me"));
		repository.save(book("a", "me"));
		repository.save(book("x", "someone-else"));
		repository.save(book("b", "me"));

		assertThat(repository.findAllByOwnerId("me")).extracting(Book::id).containsExactly("c", "a", "b");
	}

	private static Book book(String id, String ownerId) {
		return new Book(id, ownerId, "Title " + id, "Author", null, null, null, null);
	}

}
