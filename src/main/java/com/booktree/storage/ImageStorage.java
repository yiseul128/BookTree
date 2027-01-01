package com.booktree.storage;

import java.util.List;
import java.util.Optional;

/**
 * Stores image files by key. It doesn't know who owns an image, so callers must check that the
 * current user may use a key first.
 */
public interface ImageStorage {

	void save(String key, byte[] content, String contentType);

	/** Opens an image for reading, or returns empty if there is none. The caller closes it. */
	Optional<StoredImage> load(String key);

	/** Deletes an image. Does nothing if there is none. */
	void delete(String key);

	/** Deletes any number of images. Keys without an image are ignored. */
	void deleteAll(List<String> keys);

}
