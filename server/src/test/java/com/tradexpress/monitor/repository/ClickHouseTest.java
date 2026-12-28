package com.tradexpress.monitor.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import com.tradexpress.monitor.config.MonitorProperties;
import com.tradexpress.monitor.exception.TelemetryException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Sends many queries at once to a pretend ClickHouse that answers when the test says so. */
class ClickHouseTest {
  private final AtomicInteger running = new AtomicInteger();
  private final AtomicInteger asked = new AtomicInteger(100);
  private final AtomicInteger most = new AtomicInteger();
  private final CountDownLatch answers = new CountDownLatch(1);
  private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
  private HttpServer server;
  private ClickHouse clickHouse;

  @BeforeEach
  void start() throws Exception {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.setExecutor(threads);
    server.createContext(
        "/",
        exchange -> {
          if (exchange.getRequestURI().getQuery().contains("SELECT")) {
            most.accumulateAndGet(running.incrementAndGet(), Math::max);
            try {
              answers.await();
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
          }
          exchange.sendResponseHeaders(200, -1);
          exchange.close();
        });
    server.start();
    URI url = URI.create("http://localhost:" + server.getAddress().getPort());
    clickHouse =
        new ClickHouse(
            new MonitorProperties(
                new MonitorProperties.Ingest(1, 1),
                new MonitorProperties.Telemetry(url, "user", "", 7, 1, 1, 30, 1),
                30,
                500,
                Duration.ofMinutes(1),
                null,
                List.of()),
            new JsonMapper());
    clickHouse.insert("spans", List.of("{}"));
  }

  @AfterEach
  void stop() {
    answers.countDown();
    server.stop(0);
    threads.close();
  }

  @Test
  void queriesWaitForTheirTurnAndSavingDoesNot() throws Exception {
    List<Future<Boolean>> queries = ask(50);
    waitUntilRunning();
    clickHouse.insert("spans", List.of("{}"));
    answers.countDown();
    for (Future<Boolean> query : queries) {
      assertThat(query.get()).isTrue();
    }
    assertThat(most.get()).isEqualTo(ClickHouse.QUERIES_AT_ONCE);
  }

  @Test
  void refusesInsteadOfKeepingEveryThreadWaiting() throws Exception {
    ask(ClickHouse.QUERIES_AT_ONCE);
    waitUntilRunning();
    List<Future<Boolean>> late = ask(ClickHouse.MOST_WAITING + 100);
    Thread.sleep(500);
    long refused = late.stream().filter(Future::isDone).count();
    // Several can pass the check at the same moment, so the number is not exact.
    assertThat(refused).isBetween(60L, 100L);
    answers.countDown();
    int answered = 0;
    for (Future<Boolean> query : late) {
      answered += query.get() ? 1 : 0;
    }
    assertThat(answered).isEqualTo(late.size() - (int) refused);
  }

  @Test
  void theSameQuestionsShareOneAnswer() throws Exception {
    List<Future<Boolean>> same =
        IntStream.range(0, 200).mapToObj(i -> threads.submit(() -> isAnswered(7))).toList();
    Thread.sleep(500);
    assertThat(running.get()).isEqualTo(1);
    answers.countDown();
    for (Future<Boolean> query : same) {
      assertThat(query.get()).isTrue();
    }
    assertThat(most.get()).isEqualTo(1);
  }

  /** Different questions, because the same ones are asked only once. */
  private List<Future<Boolean>> ask(int count) {
    return IntStream.range(0, count)
        .mapToObj(i -> threads.submit(() -> isAnswered(asked.incrementAndGet())))
        .toList();
  }

  private boolean isAnswered(int number) {
    try {
      clickHouse.query("SELECT {n:UInt32}", Map.of("n", number), Map.class);
      return true;
    } catch (TelemetryException e) {
      assertThat(e.isTemporary()).isTrue();
      return false;
    }
  }

  private void waitUntilRunning() throws InterruptedException {
    while (running.get() < ClickHouse.QUERIES_AT_ONCE) {
      Thread.sleep(5);
    }
  }
}
