package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import org.jboss.logging.Logger;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private static final Logger LOGGER = Logger.getLogger(ReplaceWarehouseUseCase.class);

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;
  private final ArchiveWarehouseOperation archiveWarehouseOperation;

  public ReplaceWarehouseUseCase(
      WarehouseStore warehouseStore,
      LocationResolver locationResolver,
      ArchiveWarehouseOperation archiveWarehouseOperation) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
    this.archiveWarehouseOperation = archiveWarehouseOperation;
  }

  @Override
  @Transactional
  public void replace(Warehouse newWarehouse) {
    Warehouse current =
        warehouseStore
            .findActiveByBusinessUnitCode(newWarehouse.businessUnitCode)
            .orElseThrow(
                () ->
                    new WarehouseNotFoundException(
                        "No active warehouse with business unit code "
                            + newWarehouse.businessUnitCode
                            + "."));

    WarehouseRules.validateInput(newWarehouse);
    validateCapacityAndStock(newWarehouse, current);

    Location location = WarehouseRules.resolveLocation(newWarehouse, locationResolver);
    validateLocation(newWarehouse, current, location);

    archiveWarehouseOperation.archive(current);

    newWarehouse.location = location.identification;
    newWarehouse.createdAt = LocalDateTime.now();
    warehouseStore.create(newWarehouse);

    LOGGER.infof(
        "Replaced warehouse %s in %s", newWarehouse.businessUnitCode, newWarehouse.location);
  }

  private void validateCapacityAndStock(Warehouse newWarehouse, Warehouse current) {
    if (newWarehouse.capacity < current.stock) {
      throw new WarehouseValidationException(
          "Capacity cannot hold the stock of the replaced warehouse.");
    }
    if (!newWarehouse.stock.equals(current.stock)) {
      throw new WarehouseValidationException(
          "Stock must match the stock of the replaced warehouse.");
    }
  }

  private void validateLocation(Warehouse newWarehouse, Warehouse current, Location location) {
    if (!location.identification.equals(current.location)) {
      throw new WarehouseValidationException(
          "The replacement must be in the same location, " + current.location + ".");
    }

    List<Warehouse> otherWarehouses =
        warehouseStore.findActiveByLocation(location.identification).stream()
            .filter(warehouse -> !warehouse.id.equals(current.id))
            .toList();
    WarehouseRules.validateCapacityFitsLocation(newWarehouse, location, otherWarehouses);
  }
}
