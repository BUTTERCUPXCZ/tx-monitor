package com.tradexpress.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;

class UptimeCheckerTest {
  private final UptimeChecker checker = new UptimeChecker();

  @Test
  void countsARedirectAsAnAnswerAndDoesNotFollowIt() throws IOException {
    HttpServer app = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    app.createContext(
        "/",
        exchange -> {
          exchange.getResponseHeaders().add("Location", "http://nothing.invalid/");
          exchange.sendResponseHeaders(302, -1);
          exchange.close();
        });
    app.start();
    String url = "http://localhost:" + app.getAddress().getPort() + "/";
    try {
      assertThat(checker.check(url).problem()).isNull();
    } finally {
      app.stop(0);
    }
    assertThat(checker.check(url).problem()).isEqualTo("Nothing answers at this address");
  }

  @Test
  void explainsAnUnknownAddress() {
    assertThat(checker.check("http://nothing.invalid/").problem())
        .isEqualTo("The address was not found");
  }
}
