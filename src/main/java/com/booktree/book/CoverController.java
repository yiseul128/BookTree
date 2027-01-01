package com.booktree.book;

import java.io.IOException;
import java.time.Duration;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.booktree.storage.StoredImage;

@RestController
@RequestMapping("/api/books/{id}/cover")
public class CoverController {

	// Safe to cache for long, because coverUrl changes when the cover does.
	// Private, so that only the owner's browser keeps a copy and not a shared proxy.
	private static final CacheControl BROWSER_ONLY = CacheControl.maxAge(Duration.ofDays(30)).cachePrivate();

	private final CoverService service;

	public CoverController(CoverService service) {
		this.service = service;
	}

	/** A book's cover image. */
	@GetMapping
	public ResponseEntity<Resource> load(@PathVariable String id) {
		StoredImage image = service.loadCover(id);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.contentLength(image.contentLength())
				.cacheControl(BROWSER_ONLY)
				// Stops browsers from guessing another type, such as HTML, from an uploaded file's content.
				.header("X-Content-Type-Options", "nosniff")
				.body(new InputStreamResource(image.content()));
	}

	/** Uploads a book's cover (JPEG, PNG or WebP), replacing any existing one. */
	@PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public BookResponse replace(@PathVariable String id, @RequestPart MultipartFile file) throws IOException {
		return BookResponse.from(service.replaceCover(id, file.getBytes()));
	}

	/** Removes a book's cover, if it has one. */
	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remove(@PathVariable String id) {
		service.removeCover(id);
	}

}
