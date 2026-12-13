package com.fulfilment.application.monolith.location;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class LocationGatewayTest {

  @Test
  public void testWhenResolveExistingLocationShouldReturn() {
    // given
    LocationGateway locationGateway = new LocationGateway();

    // when
    Location location = locationGateway.resolveByIdentifier("ZWOLLE-001").orElseThrow();

    // then
    assertEquals("ZWOLLE-001", location.identification);
    assertEquals(40, location.maxCapacity);

  }

  @Test
  public void testWhenResolveIdentifierInDifferentCaseShouldReturnOfficialIdentifier() {
    // given
    LocationGateway locationGateway = new LocationGateway();

    // when
    Location location = locationGateway.resolveByIdentifier("zwolle-001").orElseThrow();

    // then
    assertEquals("ZWOLLE-001", location.identification);
  }

  @Test
  public void testWhenResolveUnknownIdentifierShouldReturnEmpty() {
    // given
    LocationGateway locationGateway = new LocationGateway();

    // when
    Optional<Location> location = locationGateway.resolveByIdentifier("ZWOLLE-007");

    // then
    assertTrue(location.isEmpty());
  }

  @Test
  public void testWhenResolveNullIdentifierShouldReturnEmpty() {
    // given
    LocationGateway locationGateway = new LocationGateway();

    // when
    Optional<Location> location = locationGateway.resolveByIdentifier(null);

    // then
    assertTrue(location.isEmpty());
  }

}
