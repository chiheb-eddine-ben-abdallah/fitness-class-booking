package com.fitness.booking.rest;

import com.fitness.booking.rest.dto.ErrorDto;
import com.fitness.booking.service.BusinessException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.time.Instant;

/**
 * Maps domain {@link BusinessException} instances to clean JSON error responses.
 */
@Provider
public class BusinessExceptionMapper implements ExceptionMapper<BusinessException> {

    @Override
    public Response toResponse(BusinessException exception) {
        BusinessException.ErrorType type = exception.getErrorType();
        ErrorDto body = new ErrorDto(
                type.getStatusCode(),
                type.getReason(),
                exception.getMessage(),
                Instant.now().toString());
        return Response.status(type.getStatusCode())
                .type(MediaType.APPLICATION_JSON)
                .entity(body)
                .build();
    }
}
