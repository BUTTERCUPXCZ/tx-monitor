package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.parser.StackParsers;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import tools.jackson.databind.json.JsonMapper;

class GroupingServiceTest {
  private GroupingService grouping;

  @BeforeEach
  void create() {
    try (var context = new AnnotationConfigApplicationContext("com.tradexpress.monitor.parser")) {
      grouping = new GroupingService(context.getBean(StackParsers.class));
    }
  }

  @Test
  void groupsByApplicationFramesAndIgnoresLinesAndMessages() {
    String first = java("QuoteController.quote(QuoteController.java:17)");
    String moved = java("QuoteController.quote(QuoteController.java:99)");
    String other = java("QuoteController.pay(QuoteController.java:17)");
    assertThat(key("E", "order 1", first)).isEqualTo(key("E", "order 2", moved));
    assertThat(key("E", "order 1", first)).isNotEqualTo(key("E", "order 1", other));
    assertThat(key("E", "order 1", first)).isNotEqualTo(key("F", "order 1", first));
  }

  @Test
  void withoutFramesUsesTypeAndMessageWithoutChangingParts() {
    assertThat(key("E", "order 17 failed", null)).isEqualTo(key("E", "order 9 failed", null));
    assertThat(key("E", "id 4f3a9b2c10", null)).isEqualTo(key("E", "id a81bc03d77", null));
    assertThat(key("E", "order failed", null)).isNotEqualTo(key("E", "payment failed", null));
    assertThat(key(null, "order 1", null)).isNotEqualTo(key("E", "order 1", null));
  }

  @Test
  void theDevelopersFingerprintWins() {
    var custom = Map.of(GroupingService.CUSTOM, "checkout");
    var one = grouping.group(error("A", "x", null, custom), List.of());
    var two = grouping.group(error("B", "y", java("A.a(A.java:1)"), custom), List.of());
    assertThat(one.fingerprint()).isEqualTo(two.fingerprint());
  }

  @Test
  void showsAReadableTitleAndPlace() {
    var result =
        grouping.group(error("E", "No rate\nmore", java("A.a(A.java:1)"), Map.of()), List.of());
    assertThat(result.title()).isEqualTo("No rate");
    assertThat(result.location()).isEqualTo("com.acme.A in a");
    assertThat(grouping.group(error("E", null, null, Map.of()), List.of()).title()).isEqualTo("E");
  }

  private String key(String type, String message, String stack) {
    return grouping.group(error(type, message, stack, Map.of()), List.of()).fingerprint();
  }

  private static String java(String frame) {
    return "E: m\n\tat com.acme." + frame + "\n\tat java.base/java.lang.Thread.run(Thread.java:1)";
  }

  private static ErrorMessage error(
      String type, String message, String stack, Map<String, String> attributes) {
    JsonMapper json = JsonMapper.builder().build();
    Map<String, Object> values = new java.util.HashMap<>();
    values.put("exceptionType", type);
    values.put("message", message);
    values.put("stacktrace", stack);
    values.put("language", "java");
    values.put("attributes", attributes);
    return JsonMapper.builder()
        .disable(tools.jackson.databind.DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
        .build()
        .readValue(json.writeValueAsString(values), ErrorMessage.class);
  }
}
