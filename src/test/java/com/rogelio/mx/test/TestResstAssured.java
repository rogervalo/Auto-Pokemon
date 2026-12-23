package com.rogelio.mx.test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.lessThan;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static com.rogelio.mx.constants.ApiConstants.API_BASE_URL;
import static io.restassured.RestAssured.given;

/**
 * Pruebas de la API de Pokemon: conserva los casos originales y agrega CRUD simulado.
 * Las pruebas WireMock heredan su ciclo de vida de {@link WireMockTestBase}.
 */
public class TestResstAssured extends WireMockTestBase {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
	private static final String JSON_CONTENT_TYPE = "application/json";
	private static final String DELETE_SCENARIO = "delete-spearow";

	/** R001: consulta el bloque original y comprueba que la lista no venga vacia. */
	@Test(description = "R001: The user should be able to see all the pokemons on the first page results on pokedex")
	public void testOne() {
		Response response = given()
				.baseUri(API_BASE_URL)
				.queryParam("offset", 20)
				.queryParam("limit", 20)
				.when()
				.get("pokemon");

		// REST Assured mide el tiempo en milisegundos; el limite evita respuestas excesivamente lentas.
		response.then()
				.statusCode(200)
				.time(lessThan(10000L));
		assertThat(response.jsonPath().getList("results")).isNotEmpty();
	}

	/** R002: verifica que el primer resultado del bloque sea Spearow. */
	@Test(description = "R002: The user should be able to identify the name of the first pokemon")
	public void test002() {
		Response response = given()
				.baseUri(API_BASE_URL)
				.queryParam("offset", 20)
				.queryParam("limit", 20)
				.when()
				.get("pokemon");

		response.then()
				.statusCode(200)
				.time(lessThan(10000L));
		assertThat(response.jsonPath().getString("results[0].name"))
				.as("Name Pokemon is not equals")
				.isEqualTo("spearow");
	}

	/** Comprueba que la API exponga exactamente los cinco tipos de concurso esperados. */
	@Test(description = "R002: The user should be able to identify all the pokemons contest type")
	public void test003() {
		Response response = given()
				.baseUri(API_BASE_URL)
				.when()
				.get("contest-type");

		response.then()
				.statusCode(200)
				.time(lessThan(10000L))
				.body("results", hasSize(5));
		List<String> contestTypes = response.jsonPath().getList("results.name");
		assertThat(contestTypes).containsExactlyInAnyOrder("cool", "beauty", "cute", "smart", "tough");
	}

	/** Sirve el fixture completo desde WireMock y valida campos simples y anidados del JSON. */
	@Test(description = "GET returns the full local Pokemon catalog and validates nested JSON")
	public void getCompletePokemonCatalog() throws IOException {
		wireMockServer.stubFor(get(urlEqualTo("/api/pokemon"))
				.willReturn(jsonResponse(200, readMockPokemonData())));

		Response response = wireMockRequest().get("/api/pokemon");

		response.then()
				.statusCode(200)
				.time(lessThan(2000L))
				.header("Content-Type", containsString(JSON_CONTENT_TYPE))
				.body("results", hasSize(3))
				.body("results.id", hasItems(21, 22, 37))
				.body("results[0].name", equalTo("spearow"))
				.body("results[0].types", hasSize(2))
				.body("results[0].stats[5].baseStat", instanceOf(Integer.class))
				.body("results[0].evolution.chain[0]", equalTo("spearow"))
				.body("results[0].market.currency", equalTo("USD"));
		assertThat(response.jsonPath().getList("results.name"))
				.containsExactly("spearow", "fearow", "vulpix");
		assertThat(response.jsonPath().getInt("pagination.total")).isEqualTo(3);
	}

	/** Simula dos rutas de consulta y comprueba que ambas devuelvan el mismo Pokemon. */
	@Test(description = "GET looks up a Pokemon by ID and by name")
	public void getPokemonByIdAndName() throws IOException {
		String spearow = readPokemonFromFixture(21);
		wireMockServer.stubFor(get(urlEqualTo("/api/pokemon/21"))
				.willReturn(jsonResponse(200, spearow)));
		wireMockServer.stubFor(get(urlEqualTo("/api/pokemon/spearow"))
				.willReturn(jsonResponse(200, spearow)));

		Response byId = wireMockRequest().get("/api/pokemon/21");
		Response byName = wireMockRequest().get("/api/pokemon/spearow");

		byId.then()
				.statusCode(200)
				.time(lessThan(2000L))
				.header("Content-Type", containsString(JSON_CONTENT_TYPE))
				.body("id", equalTo(21))
				.body("name", equalTo("spearow"))
				.body("abilities", hasSize(2));
		byName.then()
				.statusCode(200)
				.body("id", equalTo(21))
				.body("types[1].name", equalTo("flying"));
		assertThat(byId.jsonPath().getInt("height")).isEqualTo(3);
	}

	/** Configura la respuesta 404 y valida tanto el estado HTTP como el cuerpo de error. */
	@Test(description = "GET returns 404 when a Pokemon is not found")
	public void getUnknownPokemonReturnsNotFound() {
		wireMockServer.stubFor(get(urlPathEqualTo("/api/pokemon/999"))
				.willReturn(jsonResponse(404, "{\"status\":404,\"error\":\"Pokemon not found\"}")));

		Response response = wireMockRequest().get("/api/pokemon/999");

		response.then()
				.statusCode(404)
				.time(lessThan(2000L))
				.header("Content-Type", containsString(JSON_CONTENT_TYPE))
				.body("status", equalTo(404))
				.body("error", equalTo("Pokemon not found"));
	}

	/** Simula la creacion y verifica el recurso, el codigo 201 y sus cabeceras. */
	@Test(description = "POST creates a Pokemon and returns its Location and Content-Type")
	public void postCreatesPokemon() {
		String payload = """
				{"id":133,"name":"eevee","types":[{"slot":1,"name":"normal"}],"level":5}
				""";
		wireMockServer.stubFor(post(urlEqualTo("/api/pokemon"))
				.withRequestBody(matchingJsonPath("$.name",
						com.github.tomakehurst.wiremock.client.WireMock.equalTo("eevee")))
				.willReturn(aResponse()
						.withStatus(201)
						.withHeader("Location", "/api/pokemon/133")
						.withHeader("Content-Type", JSON_CONTENT_TYPE)
						.withBody(payload)));

		Response response = wireMockRequest()
				.contentType(JSON_CONTENT_TYPE)
				.body(payload)
				.post("/api/pokemon");

		response.then()
				.statusCode(201)
				.time(lessThan(2000L))
				.header("Location", "/api/pokemon/133")
				.header("Content-Type", containsString(JSON_CONTENT_TYPE))
				.body("id", equalTo(133))
				.body("name", equalTo("eevee"))
				.body("types[0].name", equalTo("normal"));
	}

	/** Simula el reemplazo completo del recurso con PUT y comprueba varios campos actualizados. */
	@Test(description = "PUT replaces a complete Pokemon resource")
	public void putUpdatesPokemonCompletely() {
		String payload = """
				{"id":21,"name":"spearow","height":3,"weight":2,"level":28,
				 "types":[{"slot":1,"name":"normal"},{"slot":2,"name":"flying"}],
				 "stats":{"attack":60,"speed":70}}
				""";
		wireMockServer.stubFor(put(urlEqualTo("/api/pokemon/21"))
				.withRequestBody(matchingJsonPath("$.level",
						com.github.tomakehurst.wiremock.client.WireMock.equalTo("28")))
				.willReturn(jsonResponse(200, payload)));

		Response response = wireMockRequest()
				.contentType(JSON_CONTENT_TYPE)
				.body(payload)
				.put("/api/pokemon/21");

		response.then()
				.statusCode(200)
				.time(lessThan(2000L))
				.header("Content-Type", containsString(JSON_CONTENT_TYPE))
				.body("id", equalTo(21))
				.body("level", equalTo(28))
				.body("stats.speed", equalTo(70))
				.body("types", hasSize(2));
		assertThat(response.jsonPath().getString("name")).isEqualTo("spearow");
	}

	/** Simula una actualizacion parcial: solo envia el nivel y el apodo. */
	@Test(description = "PATCH updates selected Pokemon fields without changing the others")
	public void patchUpdatesSelectedPokemonFields() {
		String payload = """
				{"level":29,"nickname":"Aerial Ace"}
				""";
		String updatedPokemon = """
				{"id":21,"name":"spearow","level":29,"nickname":"Aerial Ace"}
				""";
		wireMockServer.stubFor(patch(urlEqualTo("/api/pokemon/21"))
				.withRequestBody(matchingJsonPath("$.nickname",
						com.github.tomakehurst.wiremock.client.WireMock.equalTo("Aerial Ace")))
				.willReturn(jsonResponse(200, updatedPokemon)));

		Response response = wireMockRequest()
				.contentType(JSON_CONTENT_TYPE)
				.body(payload)
				.patch("/api/pokemon/21");

		response.then()
				.statusCode(200)
				.time(lessThan(2000L))
				.body("id", equalTo(21))
				.body("name", equalTo("spearow"))
				.body("level", equalTo(29))
				.body("nickname", equalTo("Aerial Ace"));
	}

	/** Usa un escenario WireMock para devolver 200 antes del borrado y 404 despues. */
	@Test(description = "DELETE removes a Pokemon and a later GET returns 404")
	public void deletePokemonThenReturnsNotFound() throws IOException {
		String spearow = readPokemonFromFixture(21);
		wireMockServer.stubFor(get(urlEqualTo("/api/pokemon/21"))
				.inScenario(DELETE_SCENARIO)
				.whenScenarioStateIs(Scenario.STARTED)
				.willReturn(jsonResponse(200, spearow)));
		wireMockServer.stubFor(delete(urlEqualTo("/api/pokemon/21"))
				.inScenario(DELETE_SCENARIO)
				.whenScenarioStateIs(Scenario.STARTED)
				.willSetStateTo("deleted")
				.willReturn(aResponse().withStatus(204)));
		wireMockServer.stubFor(get(urlEqualTo("/api/pokemon/21"))
				.inScenario(DELETE_SCENARIO)
				.whenScenarioStateIs("deleted")
				.willReturn(jsonResponse(404, "{\"status\":404,\"error\":\"Pokemon not found\"}")));

		// Cada peticion avanza el escenario: existente -> borrado -> no encontrado.
		wireMockRequest().get("/api/pokemon/21").then().statusCode(200);
		wireMockRequest().delete("/api/pokemon/21").then()
				.statusCode(204)
				.time(lessThan(2000L));
		wireMockRequest().get("/api/pokemon/21").then()
				.statusCode(404)
				.body("error", equalTo("Pokemon not found"));
	}

	/** Centraliza la URL base de WireMock para que las pruebas solo indiquen la ruta. */
	private io.restassured.specification.RequestSpecification wireMockRequest() {
		return given().baseUri(wireMockServer.baseUrl());
	}

	/** Construye respuestas JSON con el mismo Content-Type para todos los stubs. */
	private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder jsonResponse(
			int status, String body) {
		return aResponse()
				.withStatus(status)
				.withHeader("Content-Type", JSON_CONTENT_TYPE)
				.withBody(body);
	}

	/** Lee el fixture del classpath como UTF-8 y falla claramente si no esta disponible. */
	private static String readMockPokemonData() throws IOException {
		try (InputStream input = Objects.requireNonNull(
				TestResstAssured.class.getResourceAsStream("/mock-pokemon-data.json"),
				"mock-pokemon-data.json must be available on the test classpath")) {
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/** Extrae del fixture un registro por ID y lo serializa para usarlo como respuesta individual. */
	private static String readPokemonFromFixture(int id) throws IOException {
		JsonNode results = OBJECT_MAPPER.readTree(readMockPokemonData()).path("results");
		for (JsonNode pokemon : results) {
			if (pokemon.path("id").asInt() == id) {
				return OBJECT_MAPPER.writeValueAsString(pokemon);
			}
		}
		throw new IllegalArgumentException("Pokemon ID " + id + " is not present in the mock fixture");
	}
}
