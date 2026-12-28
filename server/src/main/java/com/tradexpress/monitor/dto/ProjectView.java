package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;
import java.util.List;

public record ProjectView(
    long id,
    String name,
    Platform platform,
    List<String> appPackages,
    boolean storeLogs,
    List<KeyView> keys) {
  public record KeyView(long id, String publicKey, boolean active) {}
}
