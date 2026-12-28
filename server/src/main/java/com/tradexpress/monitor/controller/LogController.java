package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.LogFilter;
import com.tradexpress.monitor.dto.LogView;
import com.tradexpress.monitor.service.LogService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1")
public class LogController {
  private final LogService logs;

  public LogController(LogService logs) {
    this.logs = logs;
  }

  @GetMapping("/logs")
  public List<LogView> search(@Valid @ModelAttribute LogFilter filter) {
    return logs.search(filter);
  }
}
