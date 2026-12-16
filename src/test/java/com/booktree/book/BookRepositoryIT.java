package com.booktree.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Runs {@link BookRepository} against a real MongoDB in a Docker container (Testcontainers), to
 * check the mapping, queries and indexes. Needs Docker; never touches Atlas.
 */
@DataMongoTest
@Testcontainers
// Undo the test-wide exclusion of the MongoDB auto-configuration (see config/application.properties).
@TestPropertySource(properties = "spring.autoconfigure.exclude=")
class BookRepositoryIT {

	// Same major version as the Atlas cluster.
	@Container
	@ServiceConnection
	static final MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

	@Autowired
	private BookRepository repository;

	@Autowired
	private MongoTemplate mongoTemplate;

	@BeforeEach
	void emptyCollection() {
		mongoTemplate.remove(new Query(), Book.class);
	}

	// Verifies findAllByOwnerId returns only that owner's books, oldest ID first, whatever the save order.
	@Test
	void findAllByOwnerId_returnsOnlyOwnersBooksOldestFirst() {
		Book root = book("me", null);
		Book child = book("me", root.id());
		Book grandchild = book("me", child.id());
		repository.save(grandchild);
		repository.save(book("someone-else", null));
		repository.save(root);
		repository.save(child);

		assertThat(repository.findAllByOwnerId("me")).containsExactly(root, child, grandchild);
	}

	// Verifies every field survives a save and load, and the ID is stored as an ObjectId.
	@Test
	void save_storesAllFields() {
		Book saved = repository.save(new Book(Book.newId(), "me", "Dune", "Frank Herbert",
				"users/me/books/x/cover", "Sand and politics.", 4.5, null));

		assertThat(repository.findAllByOwnerId("me")).containsExactly(saved);
		assertThat(rawDocument(saved).get("_id")).isInstanceOf(ObjectId.class);
	}

	// Verifies a root book is stored with an explicit null parentId, which the one-root index relies on.
	@Test
	void save_writesNullParentIdForRoot() {
		Book root = repository.save(book("me", null));

		Document document = rawDocument(root);
		assertThat(document).containsKey("parentId");
		assertThat(document.get("parentId")).isNull();
	}

	// Verifies the database refuses a second root book for the same owner.
	@Test
	void save_rejectsSecondRootForSameOwner() {
		repository.save(book("me", null));

		assertThatExceptionOfType(DuplicateKeyException.class)
				.isThrownBy(() -> repository.save(book("me", null)));
	}

	// Verifies the one-root rule is per owner and doesn't limit how many child books an owner has.
	@Test
	void save_allowsOneRootPerOwnerAndManyChildren() {
		Book myRoot = repository.save(book("me", null));
		repository.save(book("someone-else", null));
		repository.save(book("me", myRoot.id()));
		repository.save(book("me", myRoot.id()));

		assertThat(repository.findAllByOwnerId("me")).hasSize(3);
		assertThat(repository.findAllByOwnerId("someone-else")).hasSize(1);
	}

	// Verifies existsByOwnerId is true only for an owner who has at least one book.
	@Test
	void existsByOwnerId_reflectsWhetherOwnerHasBooks() {
		repository.save(book("me", null));

		assertThat(repository.existsByOwnerId("me")).isTrue();
		assertThat(repository.existsByOwnerId("someone-else")).isFalse();
	}

	// Verifies both indexes declared on Book (owner-and-parent, and one root per owner) are created.
	@Test
	void createsDeclaredIndexes() {
		assertThat(mongoTemplate.indexOps(Book.class).getIndexInfo())
				.extracting(IndexInfo::getName)
				.contains("owner_parent", "one_root_per_owner");
	}

	private Document rawDocument(Book book) {
		return mongoTemplate.getCollection("books")
				.find(new Document("_id", new ObjectId(book.id())))
				.first();
	}

	private static Book book(String ownerId, String parentId) {
		return new Book(Book.newId(), ownerId, "Title", "Author", null, null, null, parentId);
	}

}
