package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.StorageView;
import com.tradexpress.monitor.service.StorageService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
public class StorageController {
  private final StorageService storage;

  public StorageController(StorageService storage) {
    this.storage = storage;
  }

  @GetMapping("/api/v1/storage")
  public StorageView storage() {
    return storage.measure();
  }
}
