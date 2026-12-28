package com.booktree.book;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Storage for books, implemented by Spring Data MongoDB. Every read is scoped to an owner.
 *
 * Extends the bare {@link Repository} rather than {@code MongoRepository}, so only the methods
 * declared here exist and no unscoped query such as {@code findAll()} can be called by mistake.
 */
public interface BookRepository extends Repository<Book, String> {

	/** The owner's books, oldest first, so the tree's layout stays stable between loads. */
	@Query(value = "{ 'ownerId': ?0 }", sort = "{ '_id': 1 }")
	List<Book> findAllByOwnerId(String ownerId);

	Optional<Book> findByIdAndOwnerId(String id, String ownerId);

	boolean existsByOwnerId(String ownerId);

	Book save(Book book);

}
