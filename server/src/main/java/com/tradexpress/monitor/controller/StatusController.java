package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.SystemStatus;
import com.tradexpress.monitor.observability.FailedEvents;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("api")
public class StatusController {
  private final FailedEvents failedEvents;

  public StatusController(FailedEvents failedEvents) {
    this.failedEvents = failedEvents;
  }

  @GetMapping("/api/v1/status")
  public SystemStatus status() throws InterruptedException {
    try {
      return failedEvents.status();
    } catch (ExecutionException | TimeoutException e) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "Kafka is not reachable", e);
    }
  }
}
