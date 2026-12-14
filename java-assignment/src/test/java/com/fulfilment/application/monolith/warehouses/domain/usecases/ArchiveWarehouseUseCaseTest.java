package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ArchiveWarehouseUseCaseTest {

  @Mock WarehouseStore warehouseStore;
  @InjectMocks ArchiveWarehouseUseCase useCase;

  @Test
  public void testArchiveShouldSetArchivedAtAndUpdateStore() {
    Warehouse warehouse = new Warehouse();

    useCase.archive(warehouse);

    assertNotNull(warehouse.archivedAt);
    verify(warehouseStore).update(warehouse);
  }

  @Test
  public void testArchiveShouldRejectArchivedWarehouse() {
    LocalDateTime archivedAt = LocalDateTime.of(2024, 1, 1, 0, 0);
    Warehouse warehouse = new Warehouse();
    warehouse.archivedAt = archivedAt;

    assertThrows(WarehouseValidationException.class, () -> useCase.archive(warehouse));

    assertEquals(archivedAt, warehouse.archivedAt);
    verify(warehouseStore, never()).update(any());
  }
}
