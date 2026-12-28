package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.RawError;
import com.tradexpress.monitor.dto.Source;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PrivacyFilterTest {
  private static final Instant NOW = Instant.parse("2026-12-28T06:00:00Z");
  private static final String TRACE = "0af7651916cd43dd8448eb211c80319c";
  private static final String SPAN = "b7ad6b7169203331";

  private final PrivacyFilter filter =
      new PrivacyFilter(new AttributeFilter(new TextMasker()), Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void keepsOnlyApprovedAttributes() {
    ErrorMessage error =
        filter.filter(
            1,
            raw(
                Source.LOG,
                TRACE,
                0,
                Map.of(
                    "http.route", "/quotes/{id}",
                    "enduser.id", "maria",
                    "http.request.header.cookie", "session=1",
                    "chat.text", "hello",
                    "url.query", "email=x")));
    assertThat(error.attributes()).containsOnlyKeys("http.route");
  }

  @Test
  void keepsAllStepsBeforeTheErrorAndMasksThem() {
    String steps = "2026-12-28T06:00:00.000Z click button \"maria@example.com\"\n".repeat(20);
    ErrorMessage error =
        filter.filter(1, raw(Source.LOG, TRACE, 0, Map.of("txmonitor.steps", steps)));
    assertThat(error.attributes().get("txmonitor.steps"))
        .hasLineCount(20)
        .contains("2026-12-28T06:00:00.000Z click button \"[email]\"")
        .doesNotContain("maria");
  }

  @Test
  void keepsThePagePathWithoutQueryOrIds() {
    ErrorMessage error =
        filter.filter(
            1, raw(Source.LOG, TRACE, 0, Map.of("url.full", "https://a.ph/users/42/edit?q=1#x")));
    assertThat(error.attributes()).containsEntry("url.path", "/users/[id]/edit");
  }

  @Test
  void sameErrorAsLogAndSpanGetsOneId() {
    String log = filter.filter(1, raw(Source.LOG, TRACE, 5, Map.of())).errorId();
    String span = filter.filter(1, raw(Source.SPAN, TRACE, 9, Map.of())).errorId();
    String otherProject = filter.filter(2, raw(Source.LOG, TRACE, 5, Map.of())).errorId();
    assertThat(log).isEqualTo(span).isNotEqualTo(otherProject);
  }

  @Test
  void repeatsOutsideATraceGetDifferentIds() {
    String first = filter.filter(1, raw(Source.LOG, null, 5, Map.of())).errorId();
    String second = filter.filter(1, raw(Source.LOG, null, 9, Map.of())).errorId();
    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void replacesImpossibleTimes() {
    assertThat(filter.filter(1, raw(Source.LOG, TRACE, -1, Map.of())).occurredAt()).isEqualTo(NOW);
    assertThat(filter.filter(1, raw(Source.LOG, TRACE, 1, Map.of())).occurredAt()).isEqualTo(NOW);
  }

  @Test
  void removesTextThatPostgresCannotStoreAndCutsLongText() {
    RawError raw =
        new RawError(
            Source.LOG, 17, "E", "a\u0000b", "x".repeat(200_000), TRACE, SPAN, 0, Map.of());
    ErrorMessage error = filter.filter(1, raw);
    assertThat(error.message()).isEqualTo("ab");
    assertThat(error.stacktrace()).hasSize(100_000);
  }

  private static RawError raw(
      Source source, String traceId, long time, Map<String, String> attributes) {
    return new RawError(source, 17, "TypeError", "boom", "stack", traceId, SPAN, time, attributes);
  }
}
