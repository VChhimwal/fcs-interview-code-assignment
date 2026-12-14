package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@QuarkusTest
public class StoreEndpointTest {

  private static final String PATH = "store";

  @InjectMock LegacyStoreManagerGateway legacyStoreManagerGateway;

  @Test
  public void testCreateStoreShouldNotifyLegacySystem() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"MALM\", \"quantityProductsInStock\": 7}")
        .when()
        .post(PATH)
        .then()
        .statusCode(201)
        .body("id", notNullValue(), "name", is("MALM"), "quantityProductsInStock", is(7));

    ArgumentCaptor<Store> notifiedStore = ArgumentCaptor.forClass(Store.class);
    verify(legacyStoreManagerGateway).createStoreOnLegacySystem(notifiedStore.capture());
    assertNotNull(notifiedStore.getValue().id);
    assertEquals("MALM", notifiedStore.getValue().name);
    assertEquals(7, notifiedStore.getValue().quantityProductsInStock);
  }

  @Test
  public void testCreateStoreShouldNotNotifyLegacySystemWhenCommitFails() {
    // KALLAX already exists and the name is unique, so the insert is rejected on commit
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"KALLAX\", \"quantityProductsInStock\": 1}")
        .when()
        .post(PATH)
        .then()
        .statusCode(500);

    verify(legacyStoreManagerGateway, never()).createStoreOnLegacySystem(any());
  }

  @Test
  public void testCreateStoreWithIdShouldBeRejected() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"id\": 99, \"name\": \"BILLY\", \"quantityProductsInStock\": 1}")
        .when()
        .post(PATH)
        .then()
        .statusCode(422);

    verify(legacyStoreManagerGateway, never()).createStoreOnLegacySystem(any());
  }

  @Test
  public void testUpdateStoreShouldNotifyLegacySystemWithSavedStore() {
    Integer id = createStore("HEMNES", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"HEMNES-2\", \"quantityProductsInStock\": 8}")
        .when()
        .put(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("HEMNES-2"), "quantityProductsInStock", is(8));

    assertLegacySystemWasUpdatedWith(id, "HEMNES-2", 8);
  }

  @Test
  public void testUpdateStoreShouldNotNotifyLegacySystemWhenCommitFails() {
    Integer id = createStore("LACK", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"KALLAX\", \"quantityProductsInStock\": 8}")
        .when()
        .put(PATH + "/" + id)
        .then()
        .statusCode(500);

    verify(legacyStoreManagerGateway, never()).updateStoreOnLegacySystem(any());
  }

  @Test
  public void testUpdateUnknownStoreShouldReturnNotFound() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"UNKNOWN\", \"quantityProductsInStock\": 1}")
        .when()
        .put(PATH + "/9999")
        .then()
        .statusCode(404);

    verify(legacyStoreManagerGateway, never()).updateStoreOnLegacySystem(any());
  }

  @Test
  public void testPatchStoreShouldKeepStockWhenItIsNotSent() {
    Integer id = createStore("PAX", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"PAX-2\"}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("PAX-2"), "quantityProductsInStock", is(5));

    assertLegacySystemWasUpdatedWith(id, "PAX-2", 5);
  }

  @Test
  public void testPatchStoreShouldUpdateStockWhenCurrentStockIsZero() {
    Integer id = createStore("EKET", 0);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"EKET\", \"quantityProductsInStock\": 6}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("quantityProductsInStock", is(6));
  }

  @Test
  public void testPatchStoreWithoutNameShouldBeRejected() {
    Integer id = createStore("IVAR", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"quantityProductsInStock\": 6}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(422);

    verify(legacyStoreManagerGateway, never()).updateStoreOnLegacySystem(any());
  }

  @Test
  public void testUpdateStoreWithoutNameShouldBeRejected() {
    Integer id = createStore("KLIPPAN", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"quantityProductsInStock\": 6}")
        .when()
        .put(PATH + "/" + id)
        .then()
        .statusCode(422);

    verify(legacyStoreManagerGateway, never()).updateStoreOnLegacySystem(any());
  }

  @Test
  public void testPatchUnknownStoreShouldReturnNotFound() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"UNKNOWN\"}")
        .when()
        .patch(PATH + "/9999")
        .then()
        .statusCode(404);

    verify(legacyStoreManagerGateway, never()).updateStoreOnLegacySystem(any());
  }

  @Test
  public void testListStoresShouldIncludeCreatedStore() {
    createStore("POANG", 5);

    given().when().get(PATH).then().statusCode(200).body("name", hasItem("POANG"));
  }

  @Test
  public void testGetStoreShouldReturnStore() {
    Integer id = createStore("SODERHAMN", 5);

    given()
        .when()
        .get(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("SODERHAMN"), "quantityProductsInStock", is(5));
  }

  @Test
  public void testGetUnknownStoreShouldReturnNotFound() {
    given()
        .when()
        .get(PATH + "/9999")
        .then()
        .statusCode(404)
        .body("code", is(404), "error", is("Store with id of 9999 does not exist."));
  }

  @Test
  public void testDeleteStoreShouldRemoveStore() {
    Integer id = createStore("VITTSJO", 5);

    given().when().delete(PATH + "/" + id).then().statusCode(204);

    given().when().get(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testDeleteUnknownStoreShouldReturnNotFound() {
    given().when().delete(PATH + "/9999").then().statusCode(404);
  }

  private Integer createStore(String name, int stock) {
    return given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"" + name + "\", \"quantityProductsInStock\": " + stock + "}")
        .when()
        .post(PATH)
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  private void assertLegacySystemWasUpdatedWith(Integer id, String name, int stock) {
    ArgumentCaptor<Store> notifiedStore = ArgumentCaptor.forClass(Store.class);
    verify(legacyStoreManagerGateway).updateStoreOnLegacySystem(notifiedStore.capture());
    assertEquals(id.longValue(), notifiedStore.getValue().id);
    assertEquals(name, notifiedStore.getValue().name);
    assertEquals(stock, notifiedStore.getValue().quantityProductsInStock);
  }
}
