package com.booktree.book;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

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

	/** Adds a book under {@code parentId}, or as the root of an empty tree. */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public BookResponse create(@Valid @RequestBody CreateBookRequest request) {
		return BookResponse.from(service.addBook(request.details(), request.parentId()));
	}

	/** Replaces a book's details. A memo or rating that is null or left out is cleared. */
	@PutMapping("/{id}")
	public BookResponse update(@PathVariable String id, @Valid @RequestBody BookDetails details) {
		return BookResponse.from(service.updateBook(id, details));
	}

	/** Moves a book, with all the books below it, under another book. */
	@PutMapping("/{id}/parent")
	public BookResponse move(@PathVariable String id, @Valid @RequestBody MoveBookRequest request) {
		return BookResponse.from(service.moveBook(id, request.parentId()));
	}

	/**
	 * Deletes a book. By default the books below it are kept; {@code successorId} is the child that
	 * takes its place, and is needed only when there are several children.
	 */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String id, @RequestParam(defaultValue = "KEEP_BRANCH") DeleteMode mode,
			@RequestParam(required = false) String successorId) {
		switch (mode) {
			case KEEP_BRANCH -> service.deleteBookKeepingBranch(id, successorId);
			case DELETE_BRANCH -> service.deleteBranch(id);
		}
	}

}
