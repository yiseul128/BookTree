package com.booktree;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.booktree.book.BookRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ActuatorExposureTests {

	@Autowired
	private MockMvcTester mvc;

	// Tests run without MongoDB, so the repository and the connection factory are mocks.
	@MockitoBean
	private BookRepository bookRepository;

	@MockitoBean
	private MongoDatabaseFactory mongoDatabaseFactory;

	// Verifies the health endpoint is public and reports the app as UP.
	@Test
	void healthIsUp() {
		assertThat(mvc.get().uri("/actuator/health"))
				.hasStatusOk()
				.bodyJson().extractingPath("$.status").isEqualTo("UP");
	}

	// Verifies sensitive actuator endpoints such as env and beans are not exposed over HTTP.
	@Test
	void otherActuatorEndpointsAreNotExposed() {
		assertThat(mvc.get().uri("/actuator/env")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/actuator/beans")).hasStatus(HttpStatus.NOT_FOUND);
	}

}
