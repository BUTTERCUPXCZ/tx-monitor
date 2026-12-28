package com.tradexpress.monitor.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** The traces are shortened copies of what the sample apps really sent. */
class StackParsersTest {
  private final StackParsers parsers =
      new StackParsers(
          List.of(new JavaStackParser(), new PythonStackParser(), new BrowserStackParser()));

  @Test
  void readsJava() {
    String trace =
        """
        java.lang.IllegalStateException: No rate for route CN-PH
        \tat com.example.sample.QuoteController.quote(QuoteController.java:17)
        \tat com.example.sample.QuoteController$$SpringCGLIB$$0.quote(<generated>)
        \tat java.base/java.lang.reflect.Method.invoke(Method.java:565)
        \tat app//org.springframework.web.Handler.doInvoke(Handler.java:241)
        """;
    ParsedStack stack = parsers.parse("java", trace, List.of());
    assertThat(stack.frames()).hasSize(4);
    assertThat(stack.frames().getFirst())
        .isEqualTo(new StackFrame("quote", "com.example.sample.QuoteController", 17, null, true));
    assertThat(stack.frames().get(1).file()).isEqualTo("com.example.sample.QuoteController");
    assertThat(stack.appFrames()).hasSize(2);
  }

  @Test
  void usesTheCauseWhenOnlyTheCauseHasApplicationCode() {
    String trace =
        """
        jakarta.servlet.ServletException: failed
        \tat org.apache.catalina.Valve.invoke(Valve.java:1)
        Caused by: java.io.IOException: closed
        \tat com.acme.Reader.read(Reader.java:9)
        \t... 12 more
        """;
    ParsedStack stack = parsers.parse("java", trace, List.of());
    assertThat(stack.causeType()).isEqualTo("java.io.IOException");
    assertThat(stack.frames()).extracting(StackFrame::file).containsExactly("com.acme.Reader");
  }

  @Test
  void projectPackagesDecideWhatIsApplicationCode() {
    String trace =
        """
        x.E: m
        \tat com.vendor.Client.call(Client.java:1)
        \tat com.acmeother.A.a(A.java:1)
        \tat com.acme.Shop.pay(Shop.java:2)
        """;
    assertThat(parsers.parse("java", trace, List.of("com.acme")).appFrames())
        .extracting(StackFrame::file)
        .containsExactly("com.acme.Shop");
  }

  @Test
  void readsPythonNewestFirst() {
    String trace =
        """
        Traceback (most recent call last):
          File "/srv/app/.venv/lib/python3.14/site-packages/starlette/cors.py", line 91, in __call__
            await self.app(scope)
          File "/srv/examples/fastapi/main.py", line 22, in duty
            return rates["8528.52"]
                   ~~~~~^^^^^^^^^^^
        KeyError: '8528.52'
        """;
    ParsedStack stack = parsers.parse("python", trace, List.of());
    assertThat(stack.frames().getFirst())
        .isEqualTo(new StackFrame("duty", "fastapi/main.py", 22, null, true));
    assertThat(stack.frames().getLast().inApp()).isFalse();
  }

  @Test
  void keepsTheLastErrorOfAChainedPythonTrace() {
    String trace =
        """
        Traceback (most recent call last):
          File "/a/b/first.py", line 1, in one
        KeyError: 'x'

        The above exception was the direct cause of the following exception:

        Traceback (most recent call last):
          File "/a/b/second.py", line 2, in two
        ValueError: y
        """;
    assertThat(parsers.parse("python", trace, List.of()).frames())
        .extracting(StackFrame::file)
        .containsExactly("b/second.py");
  }

  @Test
  void readsChrome() {
    String trace =
        """
        TypeError: Cannot read properties of undefined (reading 'map')
            at throwError (http://localhost:5180/src/app.tsx:6:17)
            at batchedUpdates[amount] (http://localhost:5180/node_modules/.vite/react-dom.js:2142:12)
            at http://localhost:5180/node_modules/.vite/react-dom.js:10191:5
            at async load (https://shop.example/assets/index-Df3k9_aB.js:1:900)
        """;
    ParsedStack stack = parsers.parse("webjs", trace, List.of());
    assertThat(stack.frames()).hasSize(4);
    assertThat(stack.appFrames())
        .containsExactly(
            new StackFrame("throwError", "src/app.tsx", 6, 17, true),
            new StackFrame("load", "assets/index.js", 1, 900, true));
  }

  @Test
  void readsFirefox() {
    String trace =
        "pay@https://shop.example/src/pay.ts:4:8\n@https://shop.example/src/pay.ts:9:1\n";
    assertThat(parsers.parse("webjs", trace, List.of()).frames())
        .containsExactly(
            new StackFrame("pay", "src/pay.ts", 4, 8, true),
            new StackFrame("<anonymous>", "src/pay.ts", 9, 1, true));
  }

  @Test
  void survivesUnknownAndHostileText() {
    assertThat(parsers.parse("cobol", "at x", List.of())).isEqualTo(ParsedStack.EMPTY);
    assertThat(parsers.parse(null, null, List.of())).isEqualTo(ParsedStack.EMPTY);
    String hostile = ("at " + "a (".repeat(16_000) + "\n") + ("at " + "a.".repeat(16_000) + "(\n");
    Assertions.assertTimeoutPreemptively(
        Duration.ofSeconds(3),
        () -> {
          for (String language : List.of("java", "python", "webjs")) {
            assertThat(parsers.parse(language, hostile, List.of()).frames()).isEmpty();
          }
        });
  }
}
