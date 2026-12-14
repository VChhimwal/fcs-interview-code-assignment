package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class WarehouseRepositoryTest {

  @Inject WarehouseRepository warehouseRepository;

  @Test
  @TestTransaction
  public void testUpdateUnknownWarehouseShouldFail() {
    Warehouse warehouse = new Warehouse();
    warehouse.id = 9999L;

    assertThrows(WarehouseNotFoundException.class, () -> warehouseRepository.update(warehouse));
  }
}
