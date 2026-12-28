package com.tradexpress.monitor.dto;

/** A metric that an app sent lately. */
public record MetricInfo(String name, MetricKind kind, String unit) {}
