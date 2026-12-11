package com.booktree.book;

import java.util.List;

/**
 * Storage for books. Every read is scoped to an owner.
 *
 * <p>The in-memory implementation is used until MongoDB is added; the API and service stay the same.
 */
public interface BookRepository {

	List<Book> findAllByOwnerId(String ownerId);

	Book save(Book book);

}
