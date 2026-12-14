package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;

final class WarehouseMapper {

  private WarehouseMapper() {}

  static Warehouse toDomain(com.warehouse.api.beans.Warehouse request) {
    var warehouse = new Warehouse();
    warehouse.businessUnitCode = request.getBusinessUnitCode();
    warehouse.location = request.getLocation();
    warehouse.capacity = request.getCapacity();
    warehouse.stock = request.getStock();
    return warehouse;
  }

  static com.warehouse.api.beans.Warehouse toResponse(Warehouse warehouse) {
    var response = new com.warehouse.api.beans.Warehouse();
    response.setId(String.valueOf(warehouse.id));
    response.setBusinessUnitCode(warehouse.businessUnitCode);
    response.setLocation(warehouse.location);
    response.setCapacity(warehouse.capacity);
    response.setStock(warehouse.stock);
    return response;
  }
}
