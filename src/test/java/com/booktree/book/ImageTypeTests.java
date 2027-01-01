package com.booktree.book;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.HexFormat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImageTypeTests {

	// Verifies each supported format is recognised from the first bytes of a real file (given in hex).
	@ParameterizedTest
	@CsvSource({
			"ffd8ffe000104a464946, JPEG",
			"89504e470d0a1a0a0000000d49484452, PNG",
			"524946462400000057454250565038, WEBP" })
	void detect_recognisesSupportedFormats(String firstBytes, ImageType expected) {
		assertThat(ImageType.detect(HexFormat.of().parseHex(firstBytes))).contains(expected);
	}

	// Verifies other content is refused, including GIF, SVG and a RIFF file that is audio, not WebP.
	@ParameterizedTest
	@ValueSource(strings = { "GIF89a", "<svg xmlns='http://www.w3.org/2000/svg'/>", "RIFF1234WAVEfmt ", "text" })
	void detect_returnsEmpty_forOtherContent(String content) {
		assertThat(ImageType.detect(content.getBytes(ISO_8859_1))).isEmpty();
	}

	// Verifies files too short to hold a signature are refused rather than causing an error.
	@Test
	void detect_returnsEmpty_forTruncatedFiles() {
		assertThat(ImageType.detect(new byte[0])).isEmpty();
		assertThat(ImageType.detect("RIFF1234WEB".getBytes(ISO_8859_1))).isEmpty();
	}

}
