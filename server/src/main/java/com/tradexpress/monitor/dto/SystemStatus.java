package com.tradexpress.monitor.dto;

/**
 * State of the monitor itself.
 *
 * @param failedEvents messages that could not be saved after all attempts
 */
public record SystemStatus(long failedEvents) {}
