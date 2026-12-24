package com.example.tomatolive;

import com.example.tomatolive.exception.GlobalExceptionHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import com.example.tomatolive.security.JwtService;
import com.example.tomatolive.entity.Role;
import io.jsonwebtoken.JwtException;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TomatoliveApplicationTests {

	private MockMvc createMockMvc() {
		return MockMvcBuilders
				.standaloneSetup(new TestController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void malformedJsonReturns400() throws Exception {
		createMockMvc().perform(post("/test")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{invalid json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("MALFORMED_JSON"));
	}
	@Test
	void unexpectedExceptionReturns500() throws Exception {
		createMockMvc().perform(get("/test-error"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
	}
	@Test
	void unknownUrlReturns404() throws Exception {
		createMockMvc().perform(get("/unknown-url"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("HTTP_404"));
	}
	@Test
	void invalidBodyReturns400() throws Exception {
		createMockMvc().perform(post("/test-validation")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
	}

	@Test
	void jwtTokenCanBeCreatedAndParsed() {

		JwtService jwtService = new JwtService(
				"this-is-a-test-secret-key-with-32-bytes"
		);

		UUID userId = UUID.randomUUID();

		String token = jwtService.issue(
				userId,
				Role.CUSTOMER,
				Duration.ofHours(12)
		);

		JwtService.AuthUser user = jwtService.parse(token);

		assertEquals(userId, user.id());
		assertEquals(Role.CUSTOMER, user.role());
	}

	@Test
	void jwtWithDifferentSecretIsRejected() {

		JwtService firstService = new JwtService(
				"this-is-the-first-test-secret-32bytes"
		);

		JwtService secondService = new JwtService(
				"this-is-the-second-test-secret-32bytes"
		);

		String token = firstService.issue(
				UUID.randomUUID(),
				Role.CUSTOMER,
				Duration.ofHours(12)
		);

		assertThrows(
				JwtException.class,
				() -> secondService.parse(token)
		);
	}

	@Test
	void expiredJwtIsRejected() {

		JwtService jwtService = new JwtService(
				"this-is-a-test-secret-key-with-32-bytes"
		);

		String token = jwtService.issue(
				UUID.randomUUID(),
				Role.CUSTOMER,
				Duration.ofMillis(-1000)
		);

		assertThrows(
				JwtException.class,
				() -> jwtService.parse(token)
		);
	}


	static class TestRequest {
		public String name;
	}

	static class ValidationRequest {

		@NotBlank
		public String name;
	}

	@RestController
	static class TestController {

		@PostMapping("/test")
		public String test(@RequestBody TestRequest body) {
			return body.name;
		}
		@GetMapping("/test-error")
		public String testError() {
			throw new RuntimeException("Test error");
		}
		@PostMapping("/test-validation")
		public String testValidation(@Valid @RequestBody ValidationRequest body) {
			return body.name;
		}
	}
}

