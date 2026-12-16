package com.booktree.book;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.booktree.user.PlaceholderCurrentUser;

/**
 * Fills the local placeholder user's tree with sample books, if it is empty. Off by default: set
 * {@code booktree.sample-data.enabled=true} (for example in {@code .env}) to turn it on. Local
 * profile only.
 *
 * The tree has one root, a deep branch (six levels), a wide branch (four children of the root)
 * and a mix of ratings. It writes to whatever database {@code MONGODB_URI} points at, which is
 * why it never runs outside the local profile.
 */
@Component
@Profile("local")
@ConditionalOnBooleanProperty("booktree.sample-data.enabled")
class SampleBooks implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SampleBooks.class);

	private static final String OWNER = PlaceholderCurrentUser.ID;

	private final BookRepository repository;

	SampleBooks(BookRepository repository) {
		this.repository = repository;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (repository.existsByOwnerId(OWNER)) {
			log.info("Sample data skipped: the placeholder user already has books");
			return;
		}
		List<Book> books = books();
		books.forEach(repository::save);
		log.info("Sample data added: {} books", books.size());
	}

	/** The sample tree with fresh IDs. Parents come before their children. */
	static List<Book> books() {
		var tree = new SampleTree();
		tree.add("hobbit", null, "The Hobbit", "J.R.R. Tolkien",
				"Where it all started. A cozy adventure that made me want more maps and more journeys.", 5.0);

		// Fantasy branch (deep)
		tree.add("lotr", "hobbit", "The Lord of the Rings", "J.R.R. Tolkien",
				"The same world, but far bigger and sadder.", 5.0);
		tree.add("silmarillion", "lotr", "The Silmarillion", "J.R.R. Tolkien",
				"Dense, like reading a history book of a place that never existed.", 3.5);
		tree.add("earthsea", "lotr", "A Wizard of Earthsea", "Ursula K. Le Guin",
				"A quieter kind of magic, where names have power.", 4.5);
		tree.add("left-hand", "earthsea", "The Left Hand of Darkness", "Ursula K. Le Guin",
				"Le Guin again, this time in science fiction.", 4.0);
		tree.add("dune", "left-hand", "Dune", "Frank Herbert",
				"Another world built from the ground up: ecology, religion and politics.", 4.5);
		tree.add("foundation", "dune", "Foundation", "Isaac Asimov", null, 3.0);
		tree.add("name-of-the-wind", "earthsea", "The Name of the Wind", "Patrick Rothfuss",
				"A magic school again, told as one long story.", null);

		// Epic poem branch
		tree.add("beowulf", "hobbit", "Beowulf", "Unknown (tr. Seamus Heaney)",
				"Tolkien studied this poem, so I had to read it.", 3.5);
		tree.add("grendel", "beowulf", "Grendel", "John Gardner", "The monster's side of the story.", 4.0);

		// Non-fiction branch (wide)
		tree.add("sapiens", "hobbit", "Sapiens", "Yuval Noah Harari",
				"From imagined worlds to the stories humans actually tell each other.", 4.0);
		tree.add("guns-germs-steel", "sapiens", "Guns, Germs, and Steel", "Jared Diamond",
				"Why history unfolded the way it did.", 3.5);
		tree.add("selfish-gene", "sapiens", "The Selfish Gene", "Richard Dawkins", null, null);
		tree.add("thinking", "sapiens", "Thinking, Fast and Slow", "Daniel Kahneman",
				"How my own mind takes shortcuts.", 4.5);
		tree.add("atomic-habits", "thinking", "Atomic Habits", "James Clear",
				"Practical follow-up on how behavior works.", 3.0);

		// Single leaf off the root
		tree.add("little-prince", "hobbit", "The Little Prince", "Antoine de Saint-Exupéry",
				"Short, but I keep thinking about it.", 5.0);
		return tree.books;
	}

	/** Builds books that refer to their parents by a readable name instead of a generated ID. */
	private static final class SampleTree {

		private final Map<String, String> idsByName = new HashMap<>();

		private final List<Book> books = new ArrayList<>();

		void add(String name, String parentName, String title, String author, String memo, Double rating) {
			String id = Book.newId();
			idsByName.put(name, id);
			String parentId = parentName == null ? null : idsByName.get(parentName);
			books.add(new Book(id, OWNER, title, author, null, memo, rating, parentId));
		}

	}

}
