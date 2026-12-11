package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BookTests {

	@ParameterizedTest
	@ValueSource(doubles = { 0.5, 1.0, 2.5, 4.5, 5.0 })
	void acceptsHalfStarRatings(double rating) {
		assertThat(bookWithRating(rating).rating()).isEqualTo(rating);
	}

	@ParameterizedTest
	@ValueSource(doubles = { 0.0, 0.3, 4.75, 5.5, -1.0 })
	void rejectsInvalidRatings(double rating) {
		assertThatIllegalArgumentException().isThrownBy(() -> bookWithRating(rating));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void requiresTitle(String title) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new Book("id", "owner", title, "Author", null, null, null, null));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void requiresAuthor(String author) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new Book("id", "owner", "Title", author, null, null, null, null));
	}

	private static Book bookWithRating(double rating) {
		return new Book("id", "owner", "Title", "Author", null, null, rating, null);
	}

}
