package com.go.go_ecommerce.shared.exception;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.StubController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.StubController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returns400WithFieldErrorsWhenRequestBodyInvalid() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "", "quantity": 120}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("sku", "quantity")))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void returns400WithErrorsOnConstraintViolation() throws Exception {
        mockMvc.perform(get("/test-errors/constraint-violation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void returns400OnMalformedJson() throws Exception {
        mockMvc.perform(post("/test-errors/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Malformed JSON request body or invalid field value"));
    }

    @Test
    void returns404OnResourceNotFound() throws Exception {
        mockMvc.perform(get("/test-errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Product not found: TSH-404"));
    }

    @Test
    void returns409OnConflict() throws Exception {
        mockMvc.perform(get("/test-errors/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Insufficient available stock"));
    }

    @Test
    void returns409OnOptimisticLockingFailure() throws Exception {
        mockMvc.perform(get("/test-errors/optimistic-lock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("The resource was modified concurrently. Please retry."));
    }

    @Test
    void returns409OnDataIntegrityViolationWithoutLeakingSql() throws Exception {
        mockMvc.perform(get("/test-errors/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Request violates a data integrity constraint."))
                .andExpect(jsonPath("$.detail", not(containsString("ux_users_email"))));
    }

    @Test
    void returns422OnBusinessRuleViolation() throws Exception {
        mockMvc.perform(get("/test-errors/business-rule"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value("Cannot cancel an order that has already shipped"));
    }

    @Test
    void returns500OnUnexpectedErrorWithoutLeakingInternals() throws Exception {
        mockMvc.perform(get("/test-errors/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("An unexpected internal error occurred."))
                .andExpect(jsonPath("$.detail", not(containsString("secret internal db failure"))));
    }

    record SampleRequest(
            @NotBlank(message = "sku is required") String sku,
            @Min(1) @Max(99) int quantity) {}

    @RestController
    @RequestMapping("/test-errors")
    static class StubController {

        @PostMapping("/validate")
        void validate(@Valid @RequestBody SampleRequest request) {}

        @GetMapping("/constraint-violation")
        void constraintViolation() {
            throw new ConstraintViolationException("Invalid parameter", Set.of());
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Product", "TSH-404");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Insufficient available stock");
        }

        @GetMapping("/optimistic-lock")
        void optimisticLock() {
            throw new ObjectOptimisticLockingFailureException("InventoryLevel", 1L);
        }

        @GetMapping("/data-integrity")
        void dataIntegrity() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_users_email\"");
        }

        @GetMapping("/business-rule")
        void businessRule() {
            throw new BusinessRuleException("Cannot cancel an order that has already shipped");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret internal db failure");
        }
    }
}
