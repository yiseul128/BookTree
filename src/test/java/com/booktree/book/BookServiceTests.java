package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.booktree.user.CurrentUser;

@ExtendWith(MockitoExtension.class)
class BookServiceTests {

	@Mock
	private BookRepository repository;

	@Mock
	private CurrentUser currentUser;

	@InjectMocks
	private BookService service;

	// Verifies findMyBooks asks the repository only for the current user's books and returns them.
	@Test
	void findMyBooksQueriesByCurrentUserId() {
		Book book = new Book("b1", "user-1", "Title", "Author", null, null, null, null);
		given(currentUser.id()).willReturn("user-1");
		given(repository.findAllByOwnerId("user-1")).willReturn(List.of(book));

		assertThat(service.findMyBooks()).containsExactly(book);
		verify(repository).findAllByOwnerId("user-1");
	}

}
