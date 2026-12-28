package com.tradexpress.monitor.dto;

/**
 * The answer of an address to one check.
 *
 * @param problem why the check failed, null when the address is up
 */
public record UptimeResult(boolean up, double durationMs, String problem) {}
