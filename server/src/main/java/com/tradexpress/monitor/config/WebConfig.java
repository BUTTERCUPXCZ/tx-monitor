package com.tradexpress.monitor.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Browsers on any site may send errors; the project key decides whether they are accepted. */
@Configuration
@Profile("api")
public class WebConfig implements WebMvcConfigurer {
  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/v1/**")
        .allowedOrigins("*")
        .allowedMethods("POST")
        .allowedHeaders("content-type", "content-encoding", "x-tx-monitor-key")
        .allowCredentials(false)
        .maxAge(3600);
  }
}
