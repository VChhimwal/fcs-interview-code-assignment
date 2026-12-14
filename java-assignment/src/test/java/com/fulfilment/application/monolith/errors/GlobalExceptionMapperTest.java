package com.fulfilment.application.monolith.errors;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

public class GlobalExceptionMapperTest {

  private final GlobalExceptionMapper mapper = new GlobalExceptionMapper();

  @Test
  public void testWebApplicationExceptionShouldKeepStatusAndMessage() {
    assertResponse(422, "Name missing", new WebApplicationException("Name missing", 422));
  }

  @Test
  public void testWarehouseNotFoundShouldReturnNotFound() {
    assertResponse(404, "No such warehouse", new WarehouseNotFoundException("No such warehouse"));
  }

  @Test
  public void testWarehouseValidationShouldReturnBadRequest() {
    assertResponse(400, "Stock too high", new WarehouseValidationException("Stock too high"));
  }

  @Test
  public void testUnexpectedExceptionShouldNotExposeDetails() {
    assertResponse(500, "Internal server error", new IllegalStateException("secret detail"));
  }

  @Test
  public void testUniqueConstraintViolationShouldReturnConflict() {
    assertResponse(
        409,
        "A record with the same unique value already exists.",
        new RuntimeException(constraintViolation("23505")));
  }

  @Test
  public void testOtherConstraintViolationShouldReturnServerError() {
    // 23502 is a missing required value
    assertResponse(
        500, "Internal server error", new RuntimeException(constraintViolation("23502")));
  }

  private ConstraintViolationException constraintViolation(String sqlState) {
    return new ConstraintViolationException(
        "violation", new SQLException("violation", sqlState), "constraint");
  }

  private void assertResponse(int code, String message, Exception exception) {
    Response response = mapper.toResponse(exception);

    assertEquals(code, response.getStatus());
    assertEquals(new ErrorResponse(code, message), response.getEntity());
  }
}
