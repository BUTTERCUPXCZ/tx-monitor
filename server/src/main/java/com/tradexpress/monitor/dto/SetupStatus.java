package com.tradexpress.monitor.dto;

/**
 * @param needsAdmin true while no account exists
 */
public record SetupStatus(boolean needsAdmin) {}
