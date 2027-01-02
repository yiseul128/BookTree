package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import com.booktree.config.MongoTransactionConfig;
import com.booktree.error.ConflictException;
import com.booktree.error.NotFoundException;
import com.booktree.storage.ImageStorage;
import com.booktree.user.CurrentUser;

/**
 * Runs {@link BookService} against a real MongoDB in a Docker container, to check what depends on
 * the database: transactions, the one-root index and owner scoping. Never touches Atlas.
 */
@DataMongoTest
@Testcontainers
@Import({ BookService.class, CoverService.class, MongoTransactionConfig.class })
@TestPropertySource(properties = "spring.autoconfigure.exclude=")
class BookServiceIT {

	private static final BookDetails DETAILS = new BookDetails("Title", "Author", null, null);

	// Transactions need a replica set, which the container is started as.
	@Container
	@ServiceConnection
	static final MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet();

	@Autowired
	private BookService service;

	@MockitoSpyBean
	private BookRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@MockitoBean
	private CurrentUser currentUser;

	@MockitoBean
	private ImageStorage imageStorage;

	@BeforeEach
	void startWithEmptyTree() {
		mongoTemplate.remove(new Query(), Book.class);
		given(currentUser.id()).willReturn("me");
	}

	// Verifies a second root is refused by the database index and reported as a conflict.
	@Test
	void addBook_throwsConflict_forSecondRoot() {
		Book root = service.addBook(DETAILS, null);

		assertThatExceptionOfType(ConflictException.class).isThrownBy(() -> service.addBook(DETAILS, null));
		assertThat(service.findMyBooks()).containsExactly(root);
	}

	// Verifies deleting the root promotes the chosen child despite the one-root index, and moves its siblings.
	@Test
	void deleteBookKeepingBranch_makesChosenChildTheRoot() {
		Book root = service.addBook(DETAILS, null);
		Book first = service.addBook(DETAILS, root.id());
		Book chosen = service.addBook(DETAILS, root.id());
		Book grandchild = service.addBook(DETAILS, first.id());

		service.deleteBookKeepingBranch(root.id(), chosen.id());

		assertThat(service.findMyBooks())
				.containsExactly(first.withParent(chosen.id()), chosen.withParent(null), grandchild);
	}

	// Verifies nothing is deleted or moved when a step fails partway, because the steps share a transaction.
	@Test
	void deleteBookKeepingBranch_changesNothing_whenAStepFails() {
		Book root = service.addBook(DETAILS, null);
		Book chosen = service.addBook(DETAILS, root.id());
		Book sibling = service.addBook(DETAILS, root.id());
		willThrow(new IllegalStateException("connection lost"))
				.given(repository).save(argThat(book -> book != null && book.id().equals(sibling.id())));

		assertThatIllegalStateException()
				.isThrownBy(() -> service.deleteBookKeepingBranch(root.id(), chosen.id()));

		assertThat(service.findMyBooks()).containsExactly(root, chosen, sibling);
	}

	// Verifies deleteBranch removes a book with its descendants and leaves the rest of the tree.
	@Test
	void deleteBranch_removesOnlyThatBranch() {
		Book root = service.addBook(DETAILS, null);
		Book top = service.addBook(DETAILS, root.id());
		service.addBook(DETAILS, service.addBook(DETAILS, top.id()).id());
		Book other = service.addBook(DETAILS, root.id());

		service.deleteBranch(top.id());

		assertThat(service.findMyBooks()).containsExactly(root, other);
	}

	// Verifies a committed delete removes the covers from storage, and a storage failure doesn't undo or fail it.
	@Test
	void deleteBranch_deletesCoversAfterCommit_evenIfStorageFails() {
		Book root = service.addBook(DETAILS, null);
		Book top = service.addBook(DETAILS, root.id());
		service.replaceImageKey(top.id(), "key-top");
		willThrow(new IllegalStateException("storage is down")).given(imageStorage).deleteAll(List.of("key-top"));

		service.deleteBranch(top.id());

		verify(imageStorage).deleteAll(List.of("key-top"));
		assertThat(service.findMyBooks()).containsExactly(root);
	}

	// Verifies no cover is deleted when the delete is rolled back, because the book still needs it.
	@Test
	void deleteBookKeepingBranch_keepsCover_whenRolledBack() {
		Book root = service.addBook(DETAILS, null);
		Book child = service.addBook(DETAILS, root.id());
		service.replaceImageKey(root.id(), "key-root");
		willThrow(new IllegalStateException("connection lost"))
				.given(repository).save(argThat(book -> book != null && book.id().equals(child.id())));

		assertThatIllegalStateException().isThrownBy(() -> service.deleteBookKeepingBranch(root.id(), null));

		verifyNoInteractions(imageStorage);
		assertThat(service.findMyBooks()).containsExactly(root.withImageKey("key-root"), child);
	}

	// Verifies a moved book is stored under its new parent and the books below it still point to it.
	@Test
	void moveBook_movesWholeBranch() {
		Book root = service.addBook(DETAILS, null);
		Book moved = service.addBook(DETAILS, root.id());
		Book child = service.addBook(DETAILS, moved.id());
		Book newParent = service.addBook(DETAILS, root.id());

		service.moveBook(moved.id(), newParent.id());

		assertThat(service.findMyBooks())
				.containsExactly(root, moved.withParent(newParent.id()), child, newParent);
	}

	// Verifies a book can't be moved under its own grandchild, and the tree stays unchanged.
	@Test
	void moveBook_throwsConflict_forOwnDescendant() {
		Book root = service.addBook(DETAILS, null);
		Book top = service.addBook(DETAILS, root.id());
		Book child = service.addBook(DETAILS, top.id());
		Book grandchild = service.addBook(DETAILS, child.id());

		assertThatExceptionOfType(ConflictException.class)
				.isThrownBy(() -> service.moveBook(top.id(), grandchild.id()));

		assertThat(service.findMyBooks()).containsExactly(root, top, child, grandchild);
	}

	// Verifies another user can't branch off, edit, move or delete my book, and it stays unchanged.
	@Test
	void otherUsersCannotChangeMyBook() {
		Book mine = service.addBook(DETAILS, null);

		given(currentUser.id()).willReturn("someone-else");
		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.addBook(DETAILS, mine.id()));
		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.updateBook(mine.id(), DETAILS));
		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.replaceImageKey(mine.id(), "their-image"));
		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.moveBook(mine.id(), mine.id()));
		assertThatExceptionOfType(NotFoundException.class)
				.isThrownBy(() -> service.deleteBookKeepingBranch(mine.id(), null));
		assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.deleteBranch(mine.id()));

		assertThat(repository.findAllByOwnerId("me")).containsExactly(mine);
	}

}
