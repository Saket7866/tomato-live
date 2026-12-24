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

