package com.tradexpress.monitor.config;

import com.tradexpress.monitor.model.Platform;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under {@code tx-monitor}.
 *
 * @param accessToken the first access token of the desktop app, stored as a hash
 * @param bootstrap projects created at API startup when they do not exist yet
 */
@Validated
@ConfigurationProperties("tx-monitor")
public record MonitorProperties(
    @NotNull @Valid Ingest ingest,
    @Positive @DefaultValue("30") int retentionDays,
    @Pattern(regexp = "txt_[0-9a-f]{64}") String accessToken,
    @DefaultValue List<@Valid BootstrapProject> bootstrap) {

  public record Ingest(@Positive int maxBodyBytes, @Positive int errorsPerMinute) {}

  public record BootstrapProject(
      @NotBlank String name,
      @NotNull Platform platform,
      @NotNull @Pattern(regexp = "txm_[0-9a-f]{32}") String key) {}
}
