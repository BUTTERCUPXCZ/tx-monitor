package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;
import java.time.Instant;
import java.util.List;

public record ProjectView(
    long id,
    String name,
    Platform platform,
    List<String> appPackages,
    boolean storeLogs,
    List<KeyView> keys,
    List<Arrival> arrivals) {
  public record KeyView(long id, String publicKey, boolean active) {}

  /** When a kind of data last arrived. Kinds that never arrived are left out. */
  public record Arrival(Signal signal, Instant lastAt) {}
}
