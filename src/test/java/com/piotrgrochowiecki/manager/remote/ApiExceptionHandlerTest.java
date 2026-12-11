package com.piotrgrochowiecki.manager.remote;

import com.piotrgrochowiecki.manager.domain.exception.DataLoaderAlreadyRegisteredException;
import com.piotrgrochowiecki.manager.domain.exception.DataLoaderNotFoundException;
import com.piotrgrochowiecki.manager.domain.exception.InvalidDataLoaderUuidException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    private static final String DATA_LOADER_UUID = UUID.randomUUID().toString();

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("""
            Given data loader does not exist,
            when request is handled,
            then should respond with 404 problem detail and DATA_LOADER_NOT_FOUND code
            """)
    void should_respondWith404WhenDataLoaderNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found/" + DATA_LOADER_UUID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("DATA_LOADER_NOT_FOUND"))
                .andExpect(jsonPath("$.type").value("urn:problem-type:subscriptions-manager:data-loader-not-found"))
                .andExpect(jsonPath("$.detail").value("No data loader found with uuid " + DATA_LOADER_UUID))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("""
            Given data loader is already registered,
            when request is handled,
            then should respond with 409 problem detail and DATA_LOADER_ALREADY_REGISTERED code
            """)
    void should_respondWith409WhenDataLoaderAlreadyRegistered() throws Exception {
        mockMvc.perform(get("/test/conflict/" + DATA_LOADER_UUID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_LOADER_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.title").value("Data loader already registered"));
    }

    @Test
    @DisplayName("""
            Given data loader uuid is invalid,
            when request is handled,
            then should respond with 400 and INVALID_REQUEST code
            """)
    void should_respondWith400WhenUuidInvalid() throws Exception {
        mockMvc.perform(get("/test/invalid/" + DATA_LOADER_UUID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("""
            Given database is unavailable,
            when request is handled,
            then should respond with 503 and hide internal details
            """)
    void should_respondWith503WhenDatabaseFails() throws Exception {
        mockMvc.perform(get("/test/db/" + DATA_LOADER_UUID))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.detail").value("The service is temporarily unable to process the request"));
    }

    @Test
    @DisplayName("""
            Given unexpected exception is thrown,
            when request is handled,
            then should respond with generic 500 without leaking exception message
            """)
    void should_respondWith500WhenUnexpectedException() throws Exception {
        mockMvc.perform(get("/test/boom/" + DATA_LOADER_UUID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }

    @Test
    @DisplayName("""
            Given unsupported HTTP method,
            when request is handled,
            then should respond with 405 problem detail and INVALID_REQUEST code
            """)
    void should_respondWith405WhenMethodNotSupported() throws Exception {
        mockMvc.perform(post("/test/boom/" + DATA_LOADER_UUID))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/not-found/{uuid}")
        String notFound(@PathVariable String uuid) {
            throw new DataLoaderNotFoundException(uuid);
        }

        @GetMapping("/test/conflict/{uuid}")
        String conflict(@PathVariable String uuid) {
            throw new DataLoaderAlreadyRegisteredException(uuid);
        }

        @GetMapping("/test/invalid/{uuid}")
        String invalid(@PathVariable String uuid) {
            throw new InvalidDataLoaderUuidException("invalid " + uuid);
        }

        @GetMapping("/test/db/{uuid}")
        String db(@PathVariable String uuid) {
            throw new DataAccessResourceFailureException("jdbc://secret-host");
        }

        @GetMapping("/test/boom/{uuid}")
        String boom(@PathVariable String uuid) {
            throw new IllegalStateException("secret internals");
        }

    }

}
