package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import org.jboss.logging.Logger;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private static final Logger LOGGER = Logger.getLogger(CreateWarehouseUseCase.class);

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public CreateWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  @Override
  @Transactional
  public void create(Warehouse warehouse) {
    validateInput(warehouse);
    validateCodeIsAvailable(warehouse.businessUnitCode);

    Location location =
        locationResolver
            .resolveByIdentifier(warehouse.location)
            .orElseThrow(
                () ->
                    new WarehouseValidationException(
                        "Location " + warehouse.location + " does not exist."));
    validateLocationLimits(warehouse, location);

    // the lookup ignores case, so store the official identifier instead of the user's input
    warehouse.location = location.identification;
    warehouse.createdAt = LocalDateTime.now();
    warehouseStore.create(warehouse);

    LOGGER.infof("Created warehouse %s in %s", warehouse.businessUnitCode, warehouse.location);
  }

  private void validateInput(Warehouse warehouse) {
    if (warehouse.businessUnitCode == null || warehouse.businessUnitCode.isBlank()) {
      throw new WarehouseValidationException("Business unit code is required.");
    }
    if (warehouse.capacity == null || warehouse.capacity <= 0) {
      throw new WarehouseValidationException("Capacity must be greater than 0.");
    }
    if (warehouse.stock == null || warehouse.stock < 0) {
      throw new WarehouseValidationException("Stock must be 0 or more.");
    }
    if (warehouse.stock > warehouse.capacity) {
      throw new WarehouseValidationException("Stock does not fit in the warehouse capacity.");
    }
  }

  private void validateCodeIsAvailable(String businessUnitCode) {
    if (warehouseStore.findActiveByBusinessUnitCode(businessUnitCode).isPresent()) {
      throw new WarehouseValidationException(
          "An active warehouse with business unit code " + businessUnitCode + " already exists.");
    }
  }

  private void validateLocationLimits(Warehouse warehouse, Location location) {
    List<Warehouse> activeWarehouses =
        warehouseStore.findActiveByLocation(location.identification);

    if (activeWarehouses.size() >= location.maxNumberOfWarehouses) {
      throw new WarehouseValidationException(
          "Location " + location.identification + " has reached its maximum number of warehouses.");
    }

    int usedCapacity = activeWarehouses.stream().mapToInt(active -> active.capacity).sum();
    if (warehouse.capacity > location.maxCapacity - usedCapacity) {
      throw new WarehouseValidationException(
          "Capacity exceeds what is left in location " + location.identification + ".");
    }
  }
}
