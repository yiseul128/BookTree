package com.booktree.book;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
public class BookController {

	private final BookService service;

	public BookController(BookService service) {
		this.service = service;
	}

	/** All books in the current user's tree, linked by {@code parentId}. */
	@GetMapping
	public List<BookResponse> list() {
		return service.findMyBooks().stream().map(BookResponse::from).toList();
	}

}
