package com.booktree.storage;

import java.io.InputStream;

/**
 * An image opened for reading from {@link ImageStorage}.
 *
 * @param content must be closed after use, because it may hold a network connection
 * @param contentLength size in bytes
 */
public record StoredImage(InputStream content, String contentType, long contentLength) {
}
