package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import java.util.List;

final class WarehouseRules {

  private WarehouseRules() {}

  static void validateInput(Warehouse warehouse) {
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

  static Location resolveLocation(Warehouse warehouse, LocationResolver locationResolver) {
    return locationResolver
        .resolveByIdentifier(warehouse.location)
        .orElseThrow(
            () ->
                new WarehouseValidationException(
                    "Location " + warehouse.location + " does not exist."));
  }

  static void validateCapacityFitsLocation(
      Warehouse warehouse, Location location, List<Warehouse> otherWarehouses) {
    int usedCapacity = otherWarehouses.stream().mapToInt(other -> other.capacity).sum();
    if (warehouse.capacity > location.maxCapacity - usedCapacity) {
      throw new WarehouseValidationException(
          "Capacity exceeds what is left in location " + location.identification + ".");
    }
  }
}
