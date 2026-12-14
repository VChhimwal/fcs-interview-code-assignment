package com.fulfilment.application.monolith.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.core.IsNot.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class ProductEndpointTest {

  @Test
  public void testCrudProduct() {
    final String path = "product";

    // List all, should have all 3 products the database has initially:
    given()
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body(containsString("TONSTAD"), containsString("KALLAX"), containsString("BESTÅ"));

    // Delete the TONSTAD:
    given().when().delete(path + "/1").then().statusCode(204);

    // List all, TONSTAD should be missing now:
    given()
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body(not(containsString("TONSTAD")), containsString("KALLAX"), containsString("BESTÅ"));
  }

  @Test
  public void testCreateProductShouldReturnCreatedProduct() {
    Integer id = createProduct("MALM");

    given()
        .when()
        .get("product/" + id)
        .then()
        .statusCode(200)
        .body("name", is("MALM"), "stock", is(5));
  }

  @Test
  public void testCreateProductWithIdShouldBeRejected() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"id\": 99, \"name\": \"BILLY\"}")
        .when()
        .post("product")
        .then()
        .statusCode(422);
  }

  @Test
  public void testCreateProductWithExistingNameShouldReturnConflict() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"KALLAX\"}")
        .when()
        .post("product")
        .then()
        .statusCode(409);
  }

  @Test
  public void testUpdateProductShouldReplaceAllFields() {
    Integer id = createProduct("HEMNES");

    update(id, "{\"name\": \"HEMNES 2\", \"description\": \"Bed\", \"price\": 99.5, \"stock\": 8}")
        .statusCode(200);

    given()
        .when()
        .get("product/" + id)
        .then()
        .statusCode(200)
        .body("name", is("HEMNES 2"), "description", is("Bed"))
        .body("price", is(99.5f), "stock", is(8));
  }

  @Test
  public void testUpdateProductWithoutNameShouldBeRejected() {
    update(2, "{\"stock\": 8}").statusCode(422);
  }

  @Test
  public void testUnknownProductShouldReturnNotFound() {
    given().when().get("product/9999").then().statusCode(404);
    update(9999, "{\"name\": \"LACK\"}").statusCode(404);
    given().when().delete("product/9999").then().statusCode(404);
  }

  private Integer createProduct(String name) {
    return given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"" + name + "\", \"stock\": 5}")
        .when()
        .post("product")
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  private ValidatableResponse update(Integer id, String body) {
    return given().contentType(ContentType.JSON).body(body).when().put("product/" + id).then();
  }
}
