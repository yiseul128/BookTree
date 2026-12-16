package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BookTests {

	// Verifies ratings from 0.5 to 5 in half-star steps are accepted and kept as given.
	@ParameterizedTest
	@ValueSource(doubles = { 0.5, 1.0, 2.5, 4.5, 5.0 })
	void acceptsHalfStarRatings(double rating) {
		assertThat(bookWithRating(rating).rating()).isEqualTo(rating);
	}

	// Verifies ratings outside 0.5 to 5 or not on a half-star step are rejected.
	@ParameterizedTest
	@ValueSource(doubles = { 0.0, 0.3, 4.75, 5.5, -1.0 })
	void rejectsInvalidRatings(double rating) {
		assertThatIllegalArgumentException().isThrownBy(() -> bookWithRating(rating));
	}

	// Verifies a blank title is rejected when creating a book.
	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void requiresTitle(String title) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new Book("id", "owner", title, "Author", null, null, null, null));
	}

	// Verifies a blank author is rejected when creating a book.
	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void requiresAuthor(String author) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new Book("id", "owner", "Title", author, null, null, null, null));
	}

	// Verifies newId returns valid ObjectIds that sort in creation order, which the tree's order relies on.
	@Test
	void newIdsAreObjectIdsInCreationOrder() {
		String first = Book.newId();
		String second = Book.newId();

		assertThat(ObjectId.isValid(first)).isTrue();
		assertThat(new ObjectId(second)).isGreaterThan(new ObjectId(first));
	}

	private static Book bookWithRating(double rating) {
		return new Book("id", "owner", "Title", "Author", null, null, rating, null);
	}

}
