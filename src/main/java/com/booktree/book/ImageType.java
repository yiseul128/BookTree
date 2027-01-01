package com.booktree.book;

import static java.nio.charset.StandardCharsets.ISO_8859_1;

import java.util.Arrays;
import java.util.Optional;

/** The image formats a cover can have. */
enum ImageType {

	JPEG("image/jpeg"),
	PNG("image/png"),
	WEBP("image/webp");

	private static final byte[] JPEG_SIGNATURE = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
	private static final byte[] PNG_SIGNATURE = "\u0089PNG\r\n\u001A\n".getBytes(ISO_8859_1);
	// A WebP file is a RIFF container: "RIFF", four bytes of file size, then "WEBP".
	private static final byte[] RIFF_SIGNATURE = "RIFF".getBytes(ISO_8859_1);
	private static final byte[] WEBP_SIGNATURE = "WEBP".getBytes(ISO_8859_1);
	private static final int WEBP_SIGNATURE_OFFSET = 8;

	private final String contentType;

	ImageType(String contentType) {
		this.contentType = contentType;
	}

	String contentType() {
		return contentType;
	}

	/**
	 * Detects the format from the file's first bytes, or returns empty if it isn't supported. The
	 * file name and the content type sent by the browser aren't used, because they can be wrong.
	 */
	static Optional<ImageType> detect(byte[] file) {
		if (hasBytesAt(file, 0, JPEG_SIGNATURE)) {
			return Optional.of(JPEG);
		}
		if (hasBytesAt(file, 0, PNG_SIGNATURE)) {
			return Optional.of(PNG);
		}
		if (hasBytesAt(file, 0, RIFF_SIGNATURE) && hasBytesAt(file, WEBP_SIGNATURE_OFFSET, WEBP_SIGNATURE)) {
			return Optional.of(WEBP);
		}
		return Optional.empty();
	}

	private static boolean hasBytesAt(byte[] file, int offset, byte[] expected) {
		int end = offset + expected.length;
		return file.length >= end && Arrays.equals(file, offset, end, expected, 0, expected.length);
	}

}
