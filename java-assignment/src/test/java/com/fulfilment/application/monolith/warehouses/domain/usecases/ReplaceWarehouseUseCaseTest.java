package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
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
public class ReplaceWarehouseUseCaseTest {

  private static final String CODE = "MWH.100";
  private static final String LOCATION = "EINDHOVEN-001";

  @Mock WarehouseStore warehouseStore;
  @Mock LocationResolver locationResolver;
  @Mock ArchiveWarehouseOperation archiveWarehouseOperation;
  @InjectMocks ReplaceWarehouseUseCase useCase;

  private final Warehouse current = warehouse(1L, LOCATION, 40, 10);
  private final Warehouse other = warehouse(2L, LOCATION, 20, 0);

  @BeforeEach
  public void setUp() {
    // the location is full with 2 warehouses and has a total capacity of 70
    lenient()
        .when(warehouseStore.findActiveByBusinessUnitCode(CODE))
        .thenReturn(Optional.of(current));
    lenient()
        .when(warehouseStore.findActiveByLocation(LOCATION))
        .thenReturn(List.of(current, other));
    lenient()
        .when(locationResolver.resolveByIdentifier(LOCATION))
        .thenReturn(Optional.of(new Location(LOCATION, 2, 70)));
  }

  @Test
  public void testReplaceShouldArchiveCurrentAndCreateNewWarehouse() {
    // 50 only fits because the capacity of the replaced warehouse is not counted
    Warehouse replacement = warehouse(null, LOCATION, 50, 10);

    useCase.replace(replacement);

    var inOrder = inOrder(archiveWarehouseOperation, warehouseStore);
    inOrder.verify(archiveWarehouseOperation).archive(current);
    inOrder.verify(warehouseStore).create(replacement);
    assertNotNull(replacement.createdAt);
  }

  @Test
  public void testReplaceShouldStoreOfficialLocationIdentifier() {
    when(locationResolver.resolveByIdentifier("eindhoven-001"))
        .thenReturn(Optional.of(new Location(LOCATION, 2, 70)));
    Warehouse replacement = warehouse(null, "eindhoven-001", 50, 10);

    useCase.replace(replacement);

    assertEquals(LOCATION, replacement.location);
  }

  @Test
  public void testReplaceShouldFailWithoutActiveWarehouse() {
    when(warehouseStore.findActiveByBusinessUnitCode(CODE)).thenReturn(Optional.empty());

    assertThrows(
        WarehouseNotFoundException.class,
        () -> useCase.replace(warehouse(null, LOCATION, 50, 10)));

    verifyNothingChanged();
  }

  @Test
  public void testReplaceShouldAllowSmallerCapacityThatHoldsCurrentStock() {
    // the replaced warehouse has a capacity of 40 and a stock of 10
    Warehouse replacement = warehouse(null, LOCATION, 10, 10);

    useCase.replace(replacement);

    verify(archiveWarehouseOperation).archive(current);
    verify(warehouseStore).create(replacement);
  }

  @Test
  public void testReplaceShouldRejectCapacityBelowCurrentStock() {
    assertRejected(
        warehouse(null, LOCATION, 9, 9),
        "Capacity cannot hold the stock of the replaced warehouse.");
  }

  @Test
  public void testReplaceShouldRejectDifferentStock() {
    assertRejected(
        warehouse(null, LOCATION, 50, 11),
        "Stock must match the stock of the replaced warehouse.");
  }

  @Test
  public void testReplaceShouldRejectDifferentLocation() {
    when(locationResolver.resolveByIdentifier("HELMOND-001"))
        .thenReturn(Optional.of(new Location("HELMOND-001", 1, 45)));

    assertRejected(
        warehouse(null, "HELMOND-001", 40, 10),
        "The replacement must be in the same location, " + LOCATION + ".");
  }

  @Test
  public void testReplaceShouldRejectUnknownLocation() {
    assertRejected(warehouse(null, "PARIS-001", 40, 10), "Location PARIS-001 does not exist.");
  }

  @Test
  public void testReplaceShouldRejectCapacityAboveWhatIsLeftInLocation() {
    assertRejected(
        warehouse(null, LOCATION, 51, 10),
        "Capacity exceeds what is left in location " + LOCATION + ".");
  }

  @Test
  public void testReplaceShouldRejectInvalidInput() {
    assertRejected(warehouse(null, LOCATION, null, 10), "Capacity must be greater than 0.");
  }

  private void assertRejected(Warehouse replacement, String message) {
    var exception =
        assertThrows(WarehouseValidationException.class, () -> useCase.replace(replacement));

    assertEquals(message, exception.getMessage());
    verifyNothingChanged();
  }

  private void verifyNothingChanged() {
    verify(archiveWarehouseOperation, never()).archive(any());
    verify(warehouseStore, never()).create(any());
  }

  private static Warehouse warehouse(Long id, String location, Integer capacity, Integer stock) {
    Warehouse warehouse = new Warehouse();
    warehouse.id = id;
    warehouse.businessUnitCode = CODE;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }
}
