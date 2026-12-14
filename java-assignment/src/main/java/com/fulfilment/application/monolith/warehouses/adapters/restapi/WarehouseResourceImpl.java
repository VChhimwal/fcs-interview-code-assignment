package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseValidationException;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import io.vertx.core.http.HttpServerResponse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Optional;

@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  @Inject WarehouseStore warehouseStore;

  @Inject CreateWarehouseOperation createWarehouseOperation;

  @Inject ArchiveWarehouseOperation archiveWarehouseOperation;

  @Inject ReplaceWarehouseOperation replaceWarehouseOperation;

  @Inject HttpServerResponse httpResponse;

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseStore.getAllActive().stream().map(WarehouseMapper::toResponse).toList();
  }

  @Override
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    validateBody(data);
    var warehouse = WarehouseMapper.toDomain(data);
    createWarehouseOperation.create(warehouse);
    httpResponse.setStatusCode(201);
    return WarehouseMapper.toResponse(warehouse);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    return WarehouseMapper.toResponse(findActiveWarehouse(id));
  }

  @Override
  public void archiveAWarehouseUnitByID(String id) {
    archiveWarehouseOperation.archive(findActiveWarehouse(id));
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {
    validateBody(data);
    var warehouse = WarehouseMapper.toDomain(data);
    warehouse.businessUnitCode = businessUnitCode;
    replaceWarehouseOperation.replace(warehouse);
    return WarehouseMapper.toResponse(warehouse);
  }

  private void validateBody(Warehouse data) {
    if (data == null) {
      throw new WarehouseValidationException("Request body is required.");
    }
  }

  private com.fulfilment.application.monolith.warehouses.domain.models.Warehouse
      findActiveWarehouse(String id) {
    return parseId(id)
        .flatMap(warehouseStore::findActiveById)
        .orElseThrow(
            () -> new WarehouseNotFoundException("Warehouse with id " + id + " does not exist."));
  }

  private Optional<Long> parseId(String id) {
    try {
      return Optional.of(Long.valueOf(id));
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }
}
