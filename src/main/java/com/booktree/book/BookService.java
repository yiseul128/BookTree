package com.booktree.book;

import java.util.List;

import org.springframework.stereotype.Service;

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

}
