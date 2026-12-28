package com.booktree.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/** Runs the handler with a small controller that fails in each way, without starting the app. */
class ApiExceptionHandlerTests {

	private final MockMvcTester mvc = MockMvcTester.of(List.of(new FailingController()),
			builder -> builder.setControllerAdvice(new ApiExceptionHandler()).build());

	// Verifies an InvalidRequestException becomes a 400 ProblemDetail carrying its message.
	@Test
	void invalidRequest_returns400() {
		assertProblem(mvc.get().uri("/invalid").exchange(), HttpStatus.BAD_REQUEST, "invalid message");
	}

	// Verifies a NotFoundException becomes a 404 ProblemDetail carrying its message.
	@Test
	void notFound_returns404() {
		assertProblem(mvc.get().uri("/missing").exchange(), HttpStatus.NOT_FOUND, "missing message");
	}

	// Verifies a ConflictException becomes a 409 ProblemDetail carrying its message.
	@Test
	void conflict_returns409() {
		assertProblem(mvc.get().uri("/conflict").exchange(), HttpStatus.CONFLICT, "conflict message");
	}

	// Verifies a bean validation failure becomes a 400 ProblemDetail with a message for the invalid field.
	@Test
	void validationFailure_returns400WithFieldErrors() {
		MvcTestResult result = post("{\"name\": \" \"}");

		assertProblem(result, HttpStatus.BAD_REQUEST, "Some fields are invalid.");
		assertThat(result).bodyJson().extractingPath("$.errors.name").isEqualTo("Name is required");
	}

	// Verifies a body that isn't valid JSON becomes a 400 ProblemDetail rather than a server error.
	@Test
	void unreadableBody_returns400() {
		assertProblem(post("{not json"), HttpStatus.BAD_REQUEST, "Failed to read request");
	}

	private MvcTestResult post(String body) {
		return mvc.post().uri("/validated").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
	}

	private static void assertProblem(MvcTestResult result, HttpStatus status, String detail) {
		assertThat(result).hasStatus(status).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(status.value());
		assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(detail);
	}

	record Named(@NotBlank(message = "Name is required") String name) {
	}

	@RestController
	static class FailingController {

		@GetMapping("/invalid")
		void invalid() {
			throw new InvalidRequestException("invalid message");
		}

		@GetMapping("/missing")
		void missing() {
			throw new NotFoundException("missing message");
		}

		@GetMapping("/conflict")
		void conflict() {
			throw new ConflictException("conflict message");
		}

		@PostMapping("/validated")
		void validated(@Valid @RequestBody Named body) {
		}

	}

}
