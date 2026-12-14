package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class WarehouseEndpointTest {

  private static final String PATH = "warehouse";
  private static final long LAST_SEEDED_ID = 3;

  @Inject WarehouseRepository warehouseRepository;

  @AfterEach
  public void removeCreatedWarehouses() {
    QuarkusTransaction.requiringNew()
        .run(() -> warehouseRepository.delete("id > ?1", LAST_SEEDED_ID));
  }

  @Test
  public void testCreateWarehouseShouldReturnCreatedWarehouse() {
    create("MWH.200", "eindhoven-001", 40, 10)
        .statusCode(201)
        .body("id", notNullValue())
        .body("businessUnitCode", is("MWH.200"))
        .body("location", is("EINDHOVEN-001"))
        .body("capacity", is(40))
        .body("stock", is(10));

    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body("businessUnitCode", hasItems("MWH.001", "MWH.012", "MWH.023", "MWH.200"));
  }

  @Test
  public void testLocationLimitShouldApplyWhenLocationIsTypedInDifferentCase() {
    // ZWOLLE-001 allows 1 warehouse and already has MWH.001
    create("MWH.201", "zwolle-001", 10, 0)
        .statusCode(400)
        .body("error", is("Location ZWOLLE-001 has reached its maximum number of warehouses."));
  }

  @Test
  public void testCreateWarehouseWithActiveCodeShouldBeRejected() {
    create("MWH.001", "EINDHOVEN-001", 10, 0).statusCode(400);
  }

  @Test
  public void testCreateWarehouseWithArchivedCodeShouldBeAllowed() {
    storeArchivedWarehouse("MWH.202");

    given().when().get(PATH).then().body("businessUnitCode", not(hasItem("MWH.202")));

    create("MWH.202", "EINDHOVEN-001", 10, 0).statusCode(201);
  }

  @Test
  public void testCreateWarehouseWithoutBodyShouldBeRejected() {
    given().contentType(ContentType.JSON).when().post(PATH).then().statusCode(400);
  }

  private ValidatableResponse create(String code, String location, int capacity, int stock) {
    String body =
        """
        {"businessUnitCode": "%s", "location": "%s", "capacity": %d, "stock": %d}
        """
            .formatted(code, location, capacity, stock);
    return given().contentType(ContentType.JSON).body(body).when().post(PATH).then();
  }

  private void storeArchivedWarehouse(String code) {
    DbWarehouse warehouse = new DbWarehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = "EINDHOVEN-001";
    warehouse.capacity = 70;
    warehouse.stock = 0;
    warehouse.createdAt = LocalDateTime.now().minusYears(1);
    warehouse.archivedAt = LocalDateTime.now();
    QuarkusTransaction.requiringNew().run(() -> warehouseRepository.persist(warehouse));
  }
}
