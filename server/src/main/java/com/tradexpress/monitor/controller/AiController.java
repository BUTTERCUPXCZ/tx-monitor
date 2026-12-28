package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.AiView;
import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.service.AiService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1/ai")
public class AiController {
  private final AiService ai;

  public AiController(AiService ai) {
    this.ai = ai;
  }

  /** Without a project, all projects count. */
  @GetMapping
  public AiView overview(
      @RequestParam(required = false) Long projectId, @RequestParam TimeRange range) {
    return ai.overview(projectId, range);
  }
}
