package com.booktree.book;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

/**
 * Keeps books in memory. Data is lost when the app stops; MongoDB will replace this later.
 */
@Repository
public class InMemoryBookRepository implements BookRepository {

	private final Map<String, Book> books = new ConcurrentHashMap<>();

	@Override
	public List<Book> findAllByOwnerId(String ownerId) {
		return books.values().stream()
				.filter(book -> book.ownerId().equals(ownerId))
				.toList();
	}

	@Override
	public Book save(Book book) {
		books.put(book.id(), book);
		return book;
	}

}
