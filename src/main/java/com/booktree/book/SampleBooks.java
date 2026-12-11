package com.booktree.book;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.booktree.user.PlaceholderCurrentUser;

/**
 * Seeds a sample tree for the local placeholder user, so the tree can be viewed before adding
 * books is possible. Local profile only.
 *
 * <p>The tree has one root, a deep branch (six levels), a wide branch (four children of the root),
 * books with and without covers, and a mix of ratings. Covers are simple placeholder SVGs in
 * {@code static/sample-covers/}.
 */
@Component
@Profile("local")
class SampleBooks implements ApplicationRunner {

	private static final String OWNER = PlaceholderCurrentUser.ID;

	private final BookRepository repository;

	SampleBooks(BookRepository repository) {
		this.repository = repository;
	}

	@Override
	public void run(ApplicationArguments args) {
		books().forEach(repository::save);
	}

	static List<Book> books() {
		return List.of(
				book("hobbit", null, "The Hobbit", "J.R.R. Tolkien", "hobbit.svg",
						"Where it all started. A cozy adventure that made me want more maps and more journeys.", 5.0),

				// Fantasy branch (deep)
				book("lotr", "hobbit", "The Lord of the Rings", "J.R.R. Tolkien", "lotr.svg",
						"The same world, but far bigger and sadder.", 5.0),
				book("silmarillion", "lotr", "The Silmarillion", "J.R.R. Tolkien", null,
						"Dense, like reading a history book of a place that never existed.", 3.5),
				book("earthsea", "lotr", "A Wizard of Earthsea", "Ursula K. Le Guin", "earthsea.svg",
						"A quieter kind of magic, where names have power.", 4.5),
				book("left-hand", "earthsea", "The Left Hand of Darkness", "Ursula K. Le Guin", null,
						"Le Guin again, this time in science fiction.", 4.0),
				book("dune", "left-hand", "Dune", "Frank Herbert", "dune.svg",
						"Another world built from the ground up: ecology, religion and politics.", 4.5),
				book("foundation", "dune", "Foundation", "Isaac Asimov", null, null, 3.0),
				book("name-of-the-wind", "earthsea", "The Name of the Wind", "Patrick Rothfuss", null,
						"A magic school again, told as one long story.", null),

				// Epic poem branch
				book("beowulf", "hobbit", "Beowulf", "Unknown (tr. Seamus Heaney)", null,
						"Tolkien studied this poem, so I had to read it.", 3.5),
				book("grendel", "beowulf", "Grendel", "John Gardner", null,
						"The monster's side of the story.", 4.0),

				// Non-fiction branch (wide)
				book("sapiens", "hobbit", "Sapiens", "Yuval Noah Harari", "sapiens.svg",
						"From imagined worlds to the stories humans actually tell each other.", 4.0),
				book("guns-germs-steel", "sapiens", "Guns, Germs, and Steel", "Jared Diamond", null,
						"Why history unfolded the way it did.", 3.5),
				book("selfish-gene", "sapiens", "The Selfish Gene", "Richard Dawkins", null, null, null),
				book("thinking", "sapiens", "Thinking, Fast and Slow", "Daniel Kahneman", "thinking.svg",
						"How my own mind takes shortcuts.", 4.5),
				book("atomic-habits", "thinking", "Atomic Habits", "James Clear", null,
						"Practical follow-up on how behavior works.", 3.0),

				// Single leaf off the root
				book("little-prince", "hobbit", "The Little Prince", "Antoine de Saint-Exupéry", null,
						"Short, but I keep thinking about it.", 5.0));
	}

	private static Book book(String id, String parentId, String title, String author, String coverFile,
			String memo, Double rating) {
		String coverUrl = coverFile == null ? null : "/sample-covers/" + coverFile;
		return new Book("sample-" + id, OWNER, title, author, coverUrl, memo, rating,
				parentId == null ? null : "sample-" + parentId);
	}

}
