package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TextMaskerTest {
  private final TextMasker masker = new TextMasker();

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "No user maria@example.com|No user [email]",
        "Paid ₱12,500.50 today|Paid [amount] today",
        "Total USD 300 is wrong|Total [amount] is wrong",
        "Total is 98.50 for CN-PH|Total is [amount] for CN-PH",
        "{\"amount\": 1250.00}|{\"amount\": [amount]}",
        "Declared 98765.43 or 12,500.50|Declared [amount] or [amount]",
        "KeyError: '8528.52'|KeyError: '8528.52'",
        "Took 12345.678 ms, total 12 items|Took 12345.678 ms, total 12 items",
        "Code 8528.52.00 of version 10.12.2026|Code 8528.52.00 of version 10.12.2026",
        "Card 4111 1111 1111 1111 refused|Card [number] refused",
        "Call +639171234567|Call [number]",
        "password=hunter2 failed|password=[secret] failed",
        "{\"access_token\": \"abc123\"}|{\"access_token\": \"[secret]\"}",
        "Authorization failed: Bearer abcdefgh12345|Authorization failed: Bearer [token]",
        "GET https://a.example/x?user=5 failed|GET https://a.example/x failed",
        "at https://a.example/x.js?t=1:10:5|at https://a.example/x.js:10:5",
        "\"GET /users?name=ana HTTP/1.1\" 200|\"GET /users HTTP/1.1\" 200",
        "Login from 203.0.113.9:5521.|Login from [ip]:5521.",
        "postgres://bob:pw@db/app|postgres://db/app",
        "Order 0b1f8a52-93c4-4d8e-a1f0-5d2c7b9e6f30 missing|Order [id] missing",
      })
  void masksPrivateText(String input, String expected) {
    assertThat(masker.mask(input)).isEqualTo(expected);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Cannot read properties of undefined (reading 'map')",
        "at com.acme.Shop$1.run(Shop.java:7)",
        "at com.acme.Quote$$SpringCGLIB$$0.quote(<generated>)",
        "at com.example.App.run(App.java:1234)",
        "Connection to 127.0.0.1:5432 or 192.168.1.20 refused",
        "Started version 3.5.12",
        "Index 5 out of bounds for length 3",
        "File \"/app/main.py\", line 42, in quote",
      })
  void keepsUsefulText(String text) {
    assertThat(masker.mask(text)).isEqualTo(text);
  }

  @ParameterizedTest
  @ValueSource(strings = {"1", "eyJaaaaa-", "a@", "token", "http://a", "a.b-", "1 ", "$1,", "://"})
  void staysFastOnHostileText(String part) {
    String text = part.repeat(100_000 / part.length());
    assertTimeoutPreemptively(Duration.ofSeconds(3), () -> masker.mask(text));
  }

  @Test
  void keepsEmptyText() {
    assertThat(masker.mask("")).isEmpty();
  }
}
