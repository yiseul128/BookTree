package com.booktree.book;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

/**
 * Keeps books in memory. Data is lost when the app stops; MongoDB will replace this later.
 *
 * <p>Books are returned in the order they were first saved, so the tree's layout is stable.
 */
@Repository
public class InMemoryBookRepository implements BookRepository {

	private final Map<String, Book> books = new LinkedHashMap<>();

	@Override
	public synchronized List<Book> findAllByOwnerId(String ownerId) {
		return books.values().stream()
				.filter(book -> book.ownerId().equals(ownerId))
				.toList();
	}

	@Override
	public synchronized Book save(Book book) {
		books.put(book.id(), book);
		return book;
	}

}
