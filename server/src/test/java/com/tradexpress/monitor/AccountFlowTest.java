package com.tradexpress.monitor;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

/** Creates the admin account and signs in and out, the way the desktop app does. */
@Testcontainers
@ActiveProfiles("api")
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "tx-monitor.access-token=" + AccountFlowTest.SETUP)
class AccountFlowTest {
  static final String SETUP =
      "txt_3333333333333333333333333333333333333333333333333333333333333333";
  private static final String EMAIL = "admin@example.com";
  private static final String PASSWORD = "correct horse battery";
  private static final List<String> PUBLIC =
      List.of(
          "/api/v1/account/setup",
          "/api/v1/account/sign-in",
          "/api/v1/account/reset-password",
          "/v1/logs",
          "/v1/traces",
          "/v1/metrics");

  @Container @ServiceConnection
  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

  @Container @ServiceConnection
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

  @LocalServerPort private int port;
  @Autowired private JdbcClient jdbc;
  @Autowired private JsonMapper json;

  @Autowired
  @Qualifier("requestMappingHandlerMapping")
  private RequestMappingHandlerMapping addresses;

  private final HttpClient http = HttpClient.newHttpClient();

  @BeforeEach
  void removeAccounts() {
    jdbc.sql("DELETE FROM users").update();
  }

  @Test
  void theFirstAccountReplacesTheAccessToken() {
    assertThat(get("/account/setup", null).body()).contains("true");
    assertThat(get("/account", SETUP).body()).contains("\"needsAdmin\":true");
    assertThat(get("/projects", SETUP).statusCode()).isEqualTo(200);

    assertThat(create(SETUP.replace('3', '4'), PASSWORD).statusCode()).isEqualTo(401);
    assertThat(create(SETUP, "too short").statusCode()).isEqualTo(400);
    assertThat(create(SETUP, "é".repeat(40)).statusCode()).isEqualTo(400);
    String token = token(create(SETUP, PASSWORD));

    assertThat(get("/projects", token).statusCode()).isEqualTo(200);
    assertThat(get("/account", token).body()).contains(EMAIL, "Ana", "ADMIN");
    assertThat(get("/projects", SETUP).statusCode()).isEqualTo(401);
    assertThat(get("/account/setup", null).body()).contains("false");
    assertThat(create(SETUP, PASSWORD).statusCode()).isEqualTo(409);
  }

  @Test
  void onlyOneOfManyBecomesTheFirst() {
    List<Integer> answers =
        IntStream.range(0, 6)
            .parallel()
            .mapToObj(i -> create(SETUP, PASSWORD).statusCode())
            .toList();
    assertThat(answers).containsOnlyOnce(201).contains(409);
  }

  @Test
  void signsInAndOut() {
    create(SETUP, PASSWORD);
    String token = token(signIn(" Admin@Example.com ", PASSWORD));
    assertThat(get("/projects", token).statusCode()).isEqualTo(200);
    assertThat(post("/account/sign-out", token, Map.of()).statusCode()).isEqualTo(204);
    assertThat(get("/projects", token).statusCode()).isEqualTo(401);

    String expired = token(signIn(EMAIL, PASSWORD));
    jdbc.sql("UPDATE sign_ins SET expires_at = now()").update();
    assertThat(get("/projects", expired).statusCode()).isEqualTo(401);
  }

  @Test
  void blocksAfterFiveWrongPasswordsAlsoAtOnce() {
    create(SETUP, PASSWORD);
    HttpResponse<String> unknown = signIn("nobody@example.com", PASSWORD);
    List<HttpResponse<String>> wrong =
        IntStream.range(0, 12).parallel().mapToObj(i -> signIn(EMAIL, "wrong")).toList();
    assertThat(wrong).filteredOn(answer -> answer.statusCode() == 401).hasSize(5);
    assertThat(wrong).filteredOn(answer -> answer.statusCode() == 429).hasSize(7);
    assertThat(detail(unknown)).isEqualTo("The email or password is wrong");
    assertThat(signIn(EMAIL, PASSWORD).statusCode()).isEqualTo(429);

    jdbc.sql("UPDATE users SET blocked_until = now()").update();
    assertThat(signIn(EMAIL, "wrong").statusCode()).isEqualTo(401);
    assertThat(signIn(EMAIL, PASSWORD).statusCode()).isEqualTo(200);
  }

  @Test
  void aNewPasswordEndsTheOtherSignIns() {
    String here = token(create(SETUP, PASSWORD));
    String elsewhere = token(signIn(EMAIL, PASSWORD));
    String next = "another long password";
    assertThat(change(here, "wrong", next).statusCode()).isEqualTo(400);
    assertThat(change(here, PASSWORD, next).statusCode()).isEqualTo(204);
    assertThat(get("/projects", here).statusCode()).isEqualTo(200);
    assertThat(get("/projects", elsewhere).statusCode()).isEqualTo(401);
    assertThat(signIn(EMAIL, PASSWORD).statusCode()).isEqualTo(401);

    assertThat(reset(SETUP.replace('3', '4'), EMAIL).statusCode()).isEqualTo(401);
    assertThat(reset(here, EMAIL).statusCode()).isEqualTo(401);
    assertThat(reset(SETUP, "nobody@example.com").statusCode()).isEqualTo(404);
    String restored = token(reset(SETUP, EMAIL));
    assertThat(get("/projects", restored).statusCode()).isEqualTo(200);
    assertThat(get("/projects", here).statusCode()).isEqualTo(401);
  }

  @Test
  void everyOtherAddressNeedsASignIn() {
    int checked = 0;
    for (var mapping : addresses.getHandlerMethods().keySet()) {
      for (String path : mapping.getPatternValues()) {
        if (PUBLIC.contains(path) || path.equals("/error")) {
          continue;
        }
        for (RequestMethod method : mapping.getMethodsCondition().getMethods()) {
          var request = request(path.replaceAll("\\{[^}]*}", "1"), null);
          request.method(method.name(), HttpRequest.BodyPublishers.noBody());
          assertThat(send(request).statusCode()).as(method + " " + path).isEqualTo(401);
          checked++;
        }
      }
    }
    assertThat(checked).isGreaterThan(30);
  }

  @Test
  void keepsNoReadableSecret(CapturedOutput output) {
    String token = token(create(SETUP, PASSWORD));
    signIn(EMAIL, PASSWORD + "x".repeat(300));
    String stored =
        jdbc.sql(
                "SELECT (SELECT string_agg(u::text, '') FROM users u) || string_agg(s::text, '')"
                    + " FROM sign_ins s")
            .query(String.class)
            .single();
    assertThat(stored).contains("$2a$12$").doesNotContain(PASSWORD, token);
    assertThat(output.getAll()).doesNotContain(PASSWORD, token, SETUP);
  }

  private HttpResponse<String> create(String accessToken, String password) {
    var body =
        Map.of("accessToken", accessToken, "name", "Ana", "email", EMAIL, "password", password);
    return post("/account/setup", null, body);
  }

  private HttpResponse<String> signIn(String email, String password) {
    return post("/account/sign-in", null, Map.of("email", email, "password", password));
  }

  private HttpResponse<String> change(String token, String current, String next) {
    var body = Map.of("currentPassword", current, "newPassword", next);
    return post("/account/password", token, body);
  }

  private HttpResponse<String> reset(String accessToken, String email) {
    var body = Map.of("accessToken", accessToken, "email", email, "password", PASSWORD);
    return post("/account/reset-password", null, body);
  }

  private String token(HttpResponse<String> answer) {
    assertThat(answer.statusCode()).as(answer.body()).isBetween(200, 201);
    return json.readTree(answer.body()).get("token").asString();
  }

  private String detail(HttpResponse<String> answer) {
    return json.readTree(answer.body()).get("detail").asString();
  }

  private HttpResponse<String> get(String path, String token) {
    return send(request("/api/v1" + path, token).GET());
  }

  private HttpResponse<String> post(String path, String token, Map<String, String> body) {
    return send(
        request("/api/v1" + path, token)
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))));
  }

  private HttpRequest.Builder request(String path, String token) {
    var request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/json");
    return token == null ? request : request.header("Authorization", "Bearer " + token);
  }

  private HttpResponse<String> send(HttpRequest.Builder request) {
    try {
      return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    } catch (Exception e) {
      throw new IllegalStateException("The request failed", e);
    }
  }
}
