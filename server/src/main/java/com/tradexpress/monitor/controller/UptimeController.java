package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.TimeRange;
import com.tradexpress.monitor.dto.UptimeRequest;
import com.tradexpress.monitor.dto.UptimeUpdate;
import com.tradexpress.monitor.dto.UptimeView;
import com.tradexpress.monitor.service.UptimeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1/uptime")
public class UptimeController {
  private final UptimeService uptime;

  public UptimeController(UptimeService uptime) {
    this.uptime = uptime;
  }

  @GetMapping
  public List<UptimeView> list(@RequestParam TimeRange range) {
    return uptime.list(range);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void create(@Valid @RequestBody UptimeRequest request) {
    uptime.create(request);
  }

  @PatchMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void update(@PathVariable long id, @Valid @RequestBody UptimeUpdate update) {
    uptime.update(id, update);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    uptime.delete(id);
  }
}
