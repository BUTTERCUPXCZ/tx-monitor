package com.tradexpress.monitor.config;

import com.tradexpress.monitor.model.Platform;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under {@code tx-monitor}.
 *
 * @param eventsPerIssue how many copies of one error are kept; older ones are only counted. After a
 *     crash Kafka can deliver up to 400 errors again, and only a saved one is not counted twice
 * @param uptimeInterval the time between two checks of one address
 * @param accessToken creates the admin account and resets a forgotten password; stored as a hash
 * @param bootstrap projects created at API startup when they do not exist yet
 */
@Validated
@ConfigurationProperties("tx-monitor")
public record MonitorProperties(
    @NotNull @Valid Ingest ingest,
    @NotNull @Valid Telemetry telemetry,
    @Positive @DefaultValue("30") int retentionDays,
    @Positive @DefaultValue("500") int eventsPerIssue,
    @NotNull @DefaultValue("60s") Duration uptimeInterval,
    @Pattern(regexp = "txt_[0-9a-f]{64}") String accessToken,
    @DefaultValue List<@Valid BootstrapProject> bootstrap) {

  public record Ingest(@Positive int maxBodyBytes, @Positive int errorsPerMinute) {}

  /**
   * Performance data, logs and metrics, which are stored in ClickHouse.
   *
   * @param spansPerDay the most spans one project may save in a day
   * @param logsPerDay the most logs one project may save in a day
   * @param metricsPerDay the most measurements one project may save in a day
   */
  public record Telemetry(
      @NotNull URI url,
      @NotBlank String username,
      @NotNull @DefaultValue("") String password,
      @Positive @DefaultValue("7") int retentionDays,
      @Positive @DefaultValue("2000000") int spansPerDay,
      @Positive @DefaultValue("1000000") int logsPerDay,
      @Positive @DefaultValue("30") int metricRetentionDays,
      @Positive @DefaultValue("3000000") int metricsPerDay) {}

  public record BootstrapProject(
      @NotBlank String name,
      @NotNull Platform platform,
      @NotNull @Pattern(regexp = "txm_[0-9a-f]{32}") String key) {}
}
