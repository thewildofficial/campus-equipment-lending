package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.dto.ErrorResponse;
import edu.sst.campusequipmentlending.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTests {
    @Test
    void unexpectedFailureDoesNotLeakDetails() {
        var request = new MockHttpServletRequest("GET", "/api/listings");
        var response = new GlobalExceptionHandler().catchAll(new IllegalStateException("private detail"), request);
        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody()).isEqualTo(
                new ErrorResponse(500, "Internal server error", "/api/listings", Map.of()));
    }
}
