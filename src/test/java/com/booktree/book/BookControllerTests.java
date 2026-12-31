package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.booktree.error.ConflictException;
import com.booktree.error.InvalidRequestException;
import com.booktree.error.NotFoundException;

@WebMvcTest(BookController.class)
class BookControllerTests {

	private static final BookDetails DUNE = new BookDetails("Dune", "Frank Herbert", null, 4.5);

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private BookService service;

	// Verifies GET /api/books returns the service's books with their fields and parent links.
	@Test
	void listsBooksFromService() {
		given(service.findMyBooks()).willReturn(List.of(
				new Book("root", "me", "Root Book", "Author A", null, "memo", 4.5, null),
				new Book("child", "me", "Child Book", "Author B", null, null, null, "root")));

		var response = assertThat(mvc.get().uri("/api/books")).hasStatusOk().bodyJson();
		response.extractingPath("$[*].id").asArray().containsExactly("root", "child");
		response.extractingPath("$[0].title").isEqualTo("Root Book");
		response.extractingPath("$[0].rating").isEqualTo(4.5);
		response.extractingPath("$[1].parentId").isEqualTo("root");
	}

	// Verifies the response leaves out the owner ID and the image's storage key, which are internal.
	@Test
	void doesNotExposeOwnerOrImageKey() {
		given(service.findMyBooks()).willReturn(List.of(
				new Book("b1", "me", "Title", "Author", "users/me/books/b1/cover", null, null, null)));

		assertThat(mvc.get().uri("/api/books")).bodyJson().extractingPath("$[0]").asMap()
				.doesNotContainKeys("ownerId", "imageKey");
	}

	// Verifies POST trims the text, treats a blank memo as none, and returns 201 with the added book.
	@Test
	void create_returns201WithAddedBook() {
		given(service.addBook(DUNE, "root")).willReturn(
				new Book("b1", "me", "Dune", "Frank Herbert", null, null, 4.5, "root"));

		MvcTestResult result = post("""
				{"title": " Dune ", "author": "Frank Herbert", "memo": "  ", "rating": 4.5, "parentId": "root"}""");

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(result).bodyJson().extractingPath("$.id").isEqualTo("b1");
	}

	// Verifies POST with invalid fields returns 400 with a message per field and never calls the service.
	@Test
	void create_returns400WithFieldErrors_whenInvalid() {
		MvcTestResult result = post("""
				{"title": "\\u2003", "rating": 4.7}""");

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(result).bodyJson().extractingPath("$.errors").asMap()
				.containsEntry("title", "Title is required")
				.containsEntry("author", "Author is required")
				.containsEntry("rating", "Rating must be between 0.5 and 5 in steps of 0.5");
		verifyNoInteractions(service);
	}

	// Verifies POST returns 409 when the service refuses a second root.
	@Test
	void create_returns409_whenTreeHasRoot() {
		given(service.addBook(DUNE, null)).willThrow(new ConflictException("already has a root"));

		assertThat(post("""
				{"title": "Dune", "author": "Frank Herbert", "rating": 4.5}"""))
				.hasStatus(HttpStatus.CONFLICT)
				.bodyJson().extractingPath("$.detail").isEqualTo("already has a root");
	}

	// Verifies PUT passes the path's ID and the new details to the service and returns the saved book.
	@Test
	void update_returnsSavedBook() {
		given(service.updateBook("b1", DUNE)).willReturn(
				new Book("b1", "me", "Dune", "Frank Herbert", null, null, 4.5, "root"));

		assertThat(put("b1", """
				{"title": "Dune", "author": "Frank Herbert", "rating": 4.5}"""))
				.hasStatusOk()
				.bodyJson().extractingPath("$.title").isEqualTo("Dune");
	}

	// Verifies PUT applies the same validation as POST and never calls the service with invalid details.
	@ParameterizedTest
	@ValueSource(strings = {
			"{\"title\": \"\", \"author\": \"A\"}",
			"{\"title\": \"T\", \"author\": \" \"}",
			"{\"title\": \"T\", \"author\": \"A\", \"rating\": 5.5}" })
	void update_returns400_whenInvalid(String body) {
		assertThat(put("b1", body)).hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(service);
	}

	// Verifies PUT returns 404 when the service can't find the book for this user.
	@Test
	void update_returns404_whenBookIsMissing() {
		given(service.updateBook("gone", DUNE)).willThrow(new NotFoundException("no such book"));

		assertThat(put("gone", """
				{"title": "Dune", "author": "Frank Herbert", "rating": 4.5}"""))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	// Verifies PUT on a book's parent passes both IDs to the service and returns the moved book.
	@Test
	void move_returnsMovedBook() {
		given(service.moveBook("b1", "p2")).willReturn(
				new Book("b1", "me", "Dune", "Frank Herbert", null, null, null, "p2"));

		assertThat(put("b1/parent", "{\"parentId\": \"p2\"}")).hasStatusOk()
				.bodyJson().extractingPath("$.parentId").isEqualTo("p2");
	}

	// Verifies a move without a new parent returns 400, so a book can't be turned into a second root.
	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"parentId\": null}", "{\"parentId\": \" \"}" })
	void move_returns400_whenParentIsMissing(String body) {
		assertThat(put("b1/parent", body)).hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.errors.parentId").isEqualTo("The new parent is required");
		verifyNoInteractions(service);
	}

	// Verifies a move that breaks a tree rule returns 409 with the service's message.
	@Test
	void move_returns409_whenServiceRefuses() {
		given(service.moveBook("b1", "child")).willThrow(new ConflictException("own branch"));

		assertThat(put("b1/parent", "{\"parentId\": \"child\"}")).hasStatus(HttpStatus.CONFLICT)
				.bodyJson().extractingPath("$.detail").isEqualTo("own branch");
	}

	// Verifies DELETE without a mode keeps the branch, so leaving it out never deletes other books.
	@Test
	void delete_keepsBranchByDefault() {
		assertThat(mvc.delete().uri("/api/books/b1?successorId=c1")).hasStatus(HttpStatus.NO_CONTENT);

		verify(service).deleteBookKeepingBranch("b1", "c1");
		verifyNoMoreInteractions(service);
	}

	// Verifies DELETE with mode DELETE_BRANCH deletes the whole branch.
	@Test
	void delete_deletesBranch_whenAsked() {
		assertThat(mvc.delete().uri("/api/books/b1?mode=DELETE_BRANCH")).hasStatus(HttpStatus.NO_CONTENT);

		verify(service).deleteBranch("b1");
		verifyNoMoreInteractions(service);
	}

	// Verifies DELETE returns 400 for an unknown mode and deletes nothing.
	@Test
	void delete_returns400_whenModeIsUnknown() {
		assertThat(mvc.delete().uri("/api/books/b1?mode=EVERYTHING")).hasStatus(HttpStatus.BAD_REQUEST);
		verifyNoInteractions(service);
	}

	// Verifies DELETE returns 400 when the service refuses the successor.
	@Test
	void delete_returns400_whenSuccessorIsNotAChild() {
		willThrow(new InvalidRequestException("not a child")).given(service).deleteBookKeepingBranch("b1", "x");

		assertThat(mvc.delete().uri("/api/books/b1?successorId=x")).hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.detail").isEqualTo("not a child");
	}

	private MvcTestResult post(String body) {
		return mvc.post().uri("/api/books").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private MvcTestResult put(String path, String body) {
		return mvc.put().uri("/api/books/" + path).contentType(MediaType.APPLICATION_JSON).content(body)
				.exchange();
	}

}
