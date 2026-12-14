package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.List;
import java.util.Optional;

public interface WarehouseStore {

  List<Warehouse> getAllActive();

  List<Warehouse> findActiveByLocation(String location);

  Optional<Warehouse> findActiveById(Long id);

  void create(Warehouse warehouse);

  void update(Warehouse warehouse);

  Optional<Warehouse> findActiveByBusinessUnitCode(String buCode);

  boolean isBusinessUnitCodeUsed(String buCode);
}
