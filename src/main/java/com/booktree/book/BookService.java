package com.booktree.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booktree.error.ConflictException;
import com.booktree.error.InvalidRequestException;
import com.booktree.error.NotFoundException;
import com.booktree.user.CurrentUser;

@Service
public class BookService {

	private final BookRepository repository;

	private final CurrentUser currentUser;

	private final ApplicationEventPublisher events;

	public BookService(BookRepository repository, CurrentUser currentUser, ApplicationEventPublisher events) {
		this.repository = repository;
		this.currentUser = currentUser;
		this.events = events;
	}

	/** All books in the current user's tree. */
	public List<Book> findMyBooks() {
		return repository.findAllByOwnerId(currentUser.id());
	}

	/**
	 * One of the current user's books.
	 *
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	public Book findMyBook(String id) {
		return repository.findByIdAndOwnerId(id, currentUser.id())
				.orElseThrow(() -> new NotFoundException("This book doesn't exist. It may have been deleted."));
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
	@Transactional // so that saving can't bring back a book deleted at the same moment
	public Book updateBook(String id, BookDetails details) {
		return repository.save(findMyBook(id).withDetails(details));
	}

	/**
	 * Points one of the current user's books to another cover image. The image files themselves are
	 * handled by {@link CoverService}.
	 *
	 * @param newImageKey may be {@code null} for no cover
	 * @return the book as it was before, so the caller knows which image is no longer used
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	@Transactional
	public Book replaceImageKey(String id, String newImageKey) {
		Book previous = findMyBook(id);
		repository.save(previous.withImageKey(newImageKey));
		return previous;
	}

	/**
	 * Moves one of the current user's books, with its whole branch, under another of their books.
	 *
	 * @throws NotFoundException if either book isn't one of the user's books
	 * @throws ConflictException if the book is the root, or the new parent is in the book's own branch
	 */
	@Transactional
	public Book moveBook(String id, String newParentId) {
		Book book = findMyBook(id);
		Book newParent = findMyBook(newParentId);
		if (book.isRoot()) {
			throw new ConflictException("The first book in the tree can't be moved.");
		}
		if (isInBranchOf(book, newParent)) {
			throw new ConflictException("A book can't be moved under itself or a book in its own branch.");
		}
		// The books below still point to this one, so they move with it.
		return repository.save(book.withParent(newParent.id()));
	}

	/**
	 * Deletes one of the current user's books and keeps the books below it: one child, the
	 * successor, takes its place, and the other children move under the successor.
	 *
	 * @param successorId the child to use; may be {@code null} if the book has at most one child
	 * @throws NotFoundException if it isn't one of the user's books
	 * @throws InvalidRequestException if the successor isn't a child of the book, or is missing when
	 * there are several children to choose from
	 */
	@Transactional
	public void deleteBookKeepingBranch(String id, String successorId) {
		Book book = findMyBook(id);
		List<Book> children = repository.findAllByOwnerIdAndParentId(book.ownerId(), book.id());
		Optional<Book> successor = chooseSuccessor(children, successorId);

		// Deleted first: if it is the root, the successor can't become the root while it exists.
		delete(book.ownerId(), List.of(book));
		successor.ifPresent(chosen -> {
			repository.save(chosen.withParent(book.parentId()));
			children.stream()
					.filter(child -> !child.equals(chosen))
					.forEach(sibling -> repository.save(sibling.withParent(chosen.id())));
		});
	}

	/**
	 * Deletes one of the current user's books and every book below it.
	 *
	 * @throws NotFoundException if it isn't one of the user's books
	 */
	@Transactional
	public void deleteBranch(String id) {
		Book book = findMyBook(id);
		List<Book> allBooks = repository.findAllByOwnerId(book.ownerId());
		delete(book.ownerId(), booksInBranch(book, allBooks));
	}

	private void delete(String ownerId, List<Book> books) {
		repository.deleteAllByOwnerIdAndIdIn(ownerId, books.stream().map(Book::id).toList());
		// CoverService deletes the covers once the transaction has committed.
		events.publishEvent(BooksDeleted.of(books));
	}

	/** Walks up from {@code book} to the root, looking for {@code top} on the way. */
	private boolean isInBranchOf(Book top, Book book) {
		Book current = book;
		while (!current.id().equals(top.id())) {
			if (current.isRoot()) {
				return false;
			}
			current = findMyBook(current.parentId());
		}
		return true;
	}

	private static Optional<Book> chooseSuccessor(List<Book> children, String successorId) {
		if (successorId != null) {
			return Optional.of(children.stream()
					.filter(child -> child.id().equalsIgnoreCase(successorId))
					.findFirst()
					.orElseThrow(() -> new InvalidRequestException(
							"The book chosen to take its place isn't directly above the deleted book.")));
		}
		if (children.size() > 1) {
			throw new InvalidRequestException("Choose which book takes the deleted book's place.");
		}
		return children.stream().findFirst();
	}

	/** The given book and all its descendants. */
	private static List<Book> booksInBranch(Book top, List<Book> allBooks) {
		Map<String, List<Book>> childrenByParentId = allBooks.stream()
				.filter(book -> !book.isRoot())
				.collect(Collectors.groupingBy(Book::parentId));

		List<Book> branch = new ArrayList<>(List.of(top));
		// The list grows while it is walked, until no book in it has children left to add.
		for (int i = 0; i < branch.size(); i++) {
			branch.addAll(childrenByParentId.getOrDefault(branch.get(i).id(), List.of()));
		}
		return branch;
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

}
