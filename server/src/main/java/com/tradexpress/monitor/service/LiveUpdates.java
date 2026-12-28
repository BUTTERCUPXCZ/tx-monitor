package com.tradexpress.monitor.service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Holds the open Server-Sent Events connections. A client that reconnects should reload its data.
 */
@Service
@Profile("api")
public class LiveUpdates {
  private static final long NO_TIMEOUT = 0;

  private final List<SseEmitter> clients = new CopyOnWriteArrayList<>();

  public SseEmitter connect() {
    SseEmitter client = new SseEmitter(NO_TIMEOUT);
    client.onCompletion(() -> clients.remove(client));
    client.onError(error -> clients.remove(client));
    clients.add(client);
    send(client, SseEmitter.event().name("connected").data("{}", MediaType.APPLICATION_JSON));
    return client;
  }

  public void send(String issueChange) {
    for (SseEmitter client : clients) {
      send(client, SseEmitter.event().name("issue").data(issueChange, MediaType.APPLICATION_JSON));
    }
  }

  /** Keeps connections open and finds the ones that are gone. */
  @Scheduled(fixedDelay = 15_000)
  void heartbeat() {
    clients.forEach(client -> send(client, SseEmitter.event().comment("alive")));
  }

  /** Open streams would otherwise delay the shutdown. */
  @EventListener(ContextClosedEvent.class)
  void disconnectAll() {
    clients.forEach(SseEmitter::complete);
  }

  private void send(SseEmitter client, SseEmitter.SseEventBuilder event) {
    try {
      client.send(event);
    } catch (IOException | IllegalStateException e) {
      clients.remove(client);
    }
  }
}
