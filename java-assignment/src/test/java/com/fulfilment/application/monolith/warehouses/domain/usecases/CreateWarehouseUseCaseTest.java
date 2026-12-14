package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class CreateWarehouseUseCaseTest {

  private static final String CODE = "MWH.100";
  private static final String LOCATION = "EINDHOVEN-001";

  @Mock WarehouseStore warehouseStore;
  @Mock LocationResolver locationResolver;
  @InjectMocks CreateWarehouseUseCase useCase;

  @BeforeEach
  public void setUp() {
    // at most 2 warehouses with a total capacity of 70; lenient because some tests fail earlier
    lenient()
        .when(locationResolver.resolveByIdentifier(LOCATION))
        .thenReturn(Optional.of(new Location(LOCATION, 2, 70)));
  }

  @Test
  public void testCreateShouldStoreWarehouse() {
    Warehouse warehouse = warehouse(CODE, LOCATION, 40, 10);

    useCase.create(warehouse);

    verify(warehouseStore).create(warehouse);
    assertNotNull(warehouse.createdAt);
  }

  @Test
  public void testCreateShouldStoreOfficialLocationIdentifier() {
    when(locationResolver.resolveByIdentifier("eindhoven-001"))
        .thenReturn(Optional.of(new Location(LOCATION, 2, 70)));
    Warehouse warehouse = warehouse(CODE, "eindhoven-001", 40, 10);

    useCase.create(warehouse);

    verify(warehouseStore).findActiveByLocation(LOCATION);
    assertEquals(LOCATION, warehouse.location);
  }

  @Test
  public void testCreateShouldAllowExactlyTheRemainingCapacity() {
    when(warehouseStore.findActiveByLocation(LOCATION))
        .thenReturn(List.of(warehouse("MWH.101", LOCATION, 30, 0)));
    Warehouse warehouse = warehouse(CODE, LOCATION, 40, 40);

    useCase.create(warehouse);

    verify(warehouseStore).create(warehouse);
  }

  @Test
  public void testCreateShouldRejectCapacityAboveWhatIsLeftInLocation() {
    when(warehouseStore.findActiveByLocation(LOCATION))
        .thenReturn(List.of(warehouse("MWH.101", LOCATION, 30, 0)));

    assertRejected(
        warehouse(CODE, LOCATION, 41, 10), "Capacity exceeds what is left in location " + LOCATION + ".");
  }

  @Test
  public void testCreateShouldRejectWhenLocationIsFull() {
    when(warehouseStore.findActiveByLocation(LOCATION))
        .thenReturn(
            List.of(warehouse("MWH.101", LOCATION, 10, 0), warehouse("MWH.102", LOCATION, 10, 0)));

    assertRejected(
        warehouse(CODE, LOCATION, 10, 0),
        "Location " + LOCATION + " has reached its maximum number of warehouses.");
  }

  @Test
  public void testCreateShouldRejectCodeOfActiveWarehouse() {
    when(warehouseStore.findActiveByBusinessUnitCode(CODE))
        .thenReturn(Optional.of(warehouse(CODE, LOCATION, 10, 0)));

    assertRejected(
        warehouse(CODE, LOCATION, 40, 10),
        "An active warehouse with business unit code " + CODE + " already exists.");
  }

  @Test
  public void testCreateShouldRejectUnknownLocation() {
    assertRejected(warehouse(CODE, "PARIS-001", 40, 10), "Location PARIS-001 does not exist.");
  }

  @Test
  public void testCreateShouldRejectStockAboveCapacity() {
    assertRejected(
        warehouse(CODE, LOCATION, 40, 41), "Stock does not fit in the warehouse capacity.");
  }

  @Test
  public void testCreateShouldRejectInvalidInput() {
    assertRejected(warehouse(null, LOCATION, 40, 10), "Business unit code is required.");
    assertRejected(warehouse(" ", LOCATION, 40, 10), "Business unit code is required.");
    assertRejected(warehouse(CODE, LOCATION, null, 10), "Capacity must be greater than 0.");
    assertRejected(warehouse(CODE, LOCATION, 0, 0), "Capacity must be greater than 0.");
    assertRejected(warehouse(CODE, LOCATION, 40, null), "Stock must be 0 or more.");
    assertRejected(warehouse(CODE, LOCATION, 40, -1), "Stock must be 0 or more.");
  }

  private void assertRejected(Warehouse warehouse,
                              String message) {
    var exception =
        assertThrows(WarehouseValidationException.class, () -> useCase.create(warehouse));

    assertEquals(message, exception.getMessage());
    verify(warehouseStore, never()).create(any());
  }

  private static Warehouse warehouse(String code,
                                     String location,
                                     Integer capacity,
                                     Integer stock) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }
}
