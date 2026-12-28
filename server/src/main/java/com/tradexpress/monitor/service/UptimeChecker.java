package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.UptimeResult;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import javax.net.ssl.SSLException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Asks an address for an answer. Its content is never read. */
@Component
@Profile("worker")
public class UptimeChecker {
  static final Duration PATIENCE = Duration.ofSeconds(10);
  private static final int FIRST_ERROR = 400;

  /** Redirects count as an answer, so a check never leaves the address that was typed in. */
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(PATIENCE).followRedirects(Redirect.NEVER).build();

  public UptimeResult check(String url) {
    long start = System.nanoTime();
    String problem;
    try {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create(url))
              .timeout(PATIENCE)
              .header("User-Agent", "TX-Monitor-Uptime")
              .build();
      HttpResponse<InputStream> answer = http.send(request, BodyHandlers.ofInputStream());
      answer.body().close();
      int status = answer.statusCode();
      problem = status < FIRST_ERROR ? null : "It answered with status " + status;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      problem = "The check was interrupted";
    } catch (IOException | IllegalArgumentException e) {
      problem = explain(e);
    }
    double millis = (System.nanoTime() - start) / 1e6;
    return new UptimeResult(problem == null, millis, problem);
  }

  private static String explain(Exception e) {
    if (e instanceof HttpTimeoutException) {
      return "No answer within " + PATIENCE.toSeconds() + " seconds";
    }
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      if (cause instanceof UnresolvedAddressException) {
        return "The address was not found";
      }
    }
    return switch (e) {
      case SSLException _ -> "The secure connection failed";
      case ConnectException _ -> "Nothing answers at this address";
      default -> "The connection broke off";
    };
  }
}
