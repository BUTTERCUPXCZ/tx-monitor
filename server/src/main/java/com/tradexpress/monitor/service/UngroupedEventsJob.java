package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.repository.EventRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** At startup, puts events that were saved before issues existed into issues. */
@Component
@Profile("worker")
public class UngroupedEventsJob implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(UngroupedEventsJob.class);
  private static final int BATCH = 200;

  private final EventRepository events;
  private final EventService service;
  private final JsonMapper json;

  public UngroupedEventsJob(EventRepository events, EventService service, JsonMapper json) {
    this.events = events;
    this.service = service;
    this.json = json;
  }

  @Override
  public void run(ApplicationArguments args) {
    long lastId = 0;
    List<EventRepository.Ungrouped> batch;
    do {
      batch = events.findUngrouped(lastId, BATCH);
      for (EventRepository.Ungrouped event : batch) {
        lastId = event.id();
        group(event);
      }
    } while (batch.size() == BATCH);
  }

  private void group(EventRepository.Ungrouped event) {
    try {
      ErrorMessage error = json.readValue(event.payload(), ErrorMessage.class);
      if (!ErrorExtractor.isTelemetryItself(error.attributes().getOrDefault("logger.name", ""))) {
        service.groupSaved(event.id(), error);
      }
    } catch (JacksonException e) {
      log.warn("Event {} cannot be read and stays without an issue", event.id());
    }
  }
}
