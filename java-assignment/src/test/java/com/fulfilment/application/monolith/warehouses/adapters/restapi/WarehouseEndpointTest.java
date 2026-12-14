package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
  public void testCreateWarehouseWithArchivedCodeShouldBeRejected() {
    storeArchivedWarehouse("MWH.202");

    given().when().get(PATH).then().body("businessUnitCode", not(hasItem("MWH.202")));

    create("MWH.202", "EINDHOVEN-001", 10, 0)
        .statusCode(400)
        .body("error", is("Business unit code MWH.202 is already used."));
  }

  @Test
  public void testCreateWarehouseWithoutBodyShouldBeRejected() {
    given().contentType(ContentType.JSON).when().post(PATH).then().statusCode(400);
  }

  @Test
  public void testGetWarehouseShouldReturnWarehouse() {
    given()
        .when()
        .get(PATH + "/2")
        .then()
        .statusCode(200)
        .body("id", is("2"), "businessUnitCode", is("MWH.012"), "location", is("AMSTERDAM-001"));
  }

  @Test
  public void testGetUnknownWarehouseShouldReturnNotFound() {
    given().when().get(PATH + "/9999").then().statusCode(404);
    given().when().get(PATH + "/abc").then().statusCode(404);
  }

  @Test
  public void testArchiveWarehouseShouldKeepItAsHistoryOnly() {
    String id = create("MWH.203", "VETSBY-001", 90, 10).statusCode(201).extract().path("id");

    given().when().delete(PATH + "/" + id).then().statusCode(204);

    given().when().get(PATH + "/" + id).then().statusCode(404);
    given().when().get(PATH).then().body("businessUnitCode", not(hasItem("MWH.203")));
    assertNotNull(warehouseRepository.findById(Long.valueOf(id)).archivedAt);
  }

  @Test
  public void testArchiveWarehouseShouldFreeItsLocation() {
    // VETSBY-001 allows 1 warehouse
    String id = create("MWH.204", "VETSBY-001", 90, 10).statusCode(201).extract().path("id");
    create("MWH.205", "VETSBY-001", 90, 10).statusCode(400);

    given().when().delete(PATH + "/" + id).then().statusCode(204);

    create("MWH.205", "VETSBY-001", 90, 10).statusCode(201);
  }

  @Test
  public void testArchiveUnknownOrArchivedWarehouseShouldReturnNotFound() {
    String id = create("MWH.206", "VETSBY-001", 90, 10).statusCode(201).extract().path("id");
    given().when().delete(PATH + "/" + id).then().statusCode(204);

    given().when().delete(PATH + "/" + id).then().statusCode(404);
    given().when().delete(PATH + "/9999").then().statusCode(404);
  }

  @Test
  public void testReplaceWarehouseShouldArchiveCurrentAndReturnNewWarehouse() {
    String oldId = create("MWH.207", "VETSBY-001", 60, 10).statusCode(201).extract().path("id");

    String newId =
        replace("MWH.207", "vetsby-001", 90, 10)
            .statusCode(200)
            .body("businessUnitCode", is("MWH.207"), "location", is("VETSBY-001"))
            .body("capacity", is(90), "stock", is(10))
            .extract()
            .path("id");

    assertNotEquals(oldId, newId);
    assertNotNull(warehouseRepository.findById(Long.valueOf(oldId)).archivedAt);
    given().when().get(PATH + "/" + oldId).then().statusCode(404);
    given().when().get(PATH + "/" + newId).then().statusCode(200);
  }

  @Test
  public void testRejectedReplacementShouldKeepCurrentWarehouse() {
    String id = create("MWH.208", "VETSBY-001", 60, 10).statusCode(201).extract().path("id");

    replace("MWH.208", "VETSBY-001", 91, 10).statusCode(400);

    given().when().get(PATH + "/" + id).then().statusCode(200);
  }

  @Test
  public void testReplaceUnknownWarehouseShouldReturnNotFound() {
    replace("MWH.999", "VETSBY-001", 60, 10).statusCode(404);
  }

  private ValidatableResponse replace(String code, String location, int capacity, int stock) {
    String body =
        """
        {"location": "%s", "capacity": %d, "stock": %d}
        """
            .formatted(location, capacity, stock);
    return given()
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .post(PATH + "/" + code + "/replacement")
        .then();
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
