package com.fulfilment.application.monolith.errors;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.hibernate.exception.ConstraintViolationException;
import org.jboss.logging.Logger;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Exception> {

  private static final Logger LOGGER = Logger.getLogger(GlobalExceptionMapper.class);

  // PostgreSQL error code for a duplicate value in a unique column
  private static final String UNIQUE_VIOLATION = "23505";

  @Override
  public Response toResponse(Exception exception) {
    if (exception instanceof WebApplicationException e) {
      return respond(e.getResponse().getStatus(), e.getMessage(), e);
    }
    if (exception instanceof WarehouseNotFoundException) {
      return respond(404, exception.getMessage(), exception);
    }
    if (exception instanceof WarehouseValidationException) {
      return respond(400, exception.getMessage(), exception);
    }
    if (isUniqueConstraintViolation(exception)) {
      return respond(409, "A record with the same unique value already exists.", exception);
    }
    return respond(500, "Internal server error", exception);
  }

  private Response respond(int code, String message, Exception exception) {
    if (code >= 500) {
      LOGGER.error("Failed to handle request", exception);
    } else {
      LOGGER.infof("Request rejected with %d: %s", code, message);
    }
    return Response.status(code)
        .type(MediaType.APPLICATION_JSON)
        .entity(new ErrorResponse(code, message))
        .build();
  }

  private boolean isUniqueConstraintViolation(Throwable exception) {
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException violation) {
        return UNIQUE_VIOLATION.equals(violation.getSQLState());
      }
    }
    return false;
  }
}
