package com.fitness.booking.rest;

import com.fitness.booking.rest.dto.ErrorDto;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.time.Instant;

/**
 * Ensures unexpected exceptions never leak stack traces in API responses.
 */
@Provider
public class FallbackExceptionMapper implements ExceptionMapper<Throwable> {

    @Override
    public Response toResponse(Throwable exception) {
        ErrorDto body = new ErrorDto(
                500,
                "Internal Server Error",
                "An unexpected error occurred.",
                Instant.now().toString());
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
