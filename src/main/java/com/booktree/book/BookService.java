package com.booktree.book;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.booktree.error.ConflictException;
import com.booktree.error.NotFoundException;
import com.booktree.user.CurrentUser;

@Service
public class BookService {

	private final BookRepository repository;

	private final CurrentUser currentUser;

	public BookService(BookRepository repository, CurrentUser currentUser) {
		this.repository = repository;
		this.currentUser = currentUser;
	}

	/** All books in the current user's tree. */
	public List<Book> findMyBooks() {
		return repository.findAllByOwnerId(currentUser.id());
	}

	/**
	 * Adds a book to the current user's tree.
	 *
	 * @param parentId the book to branch off, or {@code null} to add the root of an empty tree
	 * @throws NotFoundException if the parent isn't one of the user's books
	 * @throws ConflictException if there is no parent and the tree already has a root
	 */
	public Book addBook(BookDetails details, String parentId) {
		return parentId == null ? addRoot(details) : addChild(details, findMyBook(parentId));
	}

	/**
	 * Replaces the details of one of the current user's books.
	 *
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	public Book updateBook(String id, BookDetails details) {
		return repository.save(findMyBook(id).withDetails(details));
	}

	private Book addRoot(BookDetails details) {
		try {
			return repository.save(newBook(details, null));
		}
		catch (DuplicateKeyException rootExists) {
			// The database allows one root per owner, which also covers two requests at once.
			throw new ConflictException("Your tree already has a first book. Add this one as a branch instead.");
		}
	}

	private Book addChild(BookDetails details, Book parent) {
		// The parent's stored ID, not the one in the request, which may differ in letter case.
		return repository.save(newBook(details, parent.id()));
	}

	private Book newBook(BookDetails details, String parentId) {
		return new Book(Book.newId(), currentUser.id(), details.title(), details.author(), null,
				details.memo(), details.rating(), parentId);
	}

	private Book findMyBook(String id) {
		return repository.findByIdAndOwnerId(id, currentUser.id())
				.orElseThrow(() -> new NotFoundException("This book doesn't exist. It may have been deleted."));
	}

}
