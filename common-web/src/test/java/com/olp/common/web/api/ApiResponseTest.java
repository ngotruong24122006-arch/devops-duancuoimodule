package com.olp.common.web.api;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void okWrapsData() {
        ApiResponse<String> response = ApiResponse.ok("x");

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isEqualTo("x");
        assertThat(response.error()).isNull();
        assertThat(response.timestamp()).isNotNull();
    }

    @Test
    void failureCarriesError() {
        ErrorResponse error = new ErrorResponse("NOT_FOUND", "m", 404, "/p", List.of(), "cid");
        ApiResponse<Void> response = ApiResponse.failure("m", error);

        assertThat(response.success()).isFalse();
        assertThat(response.error().code()).isEqualTo("NOT_FOUND");
        assertThat(response.data()).isNull();
    }

    @Test
    void pageResponseMapsPage() {
        PageImpl<Integer> page = new PageImpl<>(List.of(1, 2), PageRequest.of(0, 2), 5);

        PageResponse<String> mapped = PageResponse.of(page, i -> "n" + i);

        assertThat(mapped.content()).containsExactly("n1", "n2");
        assertThat(mapped.totalElements()).isEqualTo(5);
        assertThat(mapped.totalPages()).isEqualTo(3);
        assertThat(mapped.last()).isFalse();
    }
}
