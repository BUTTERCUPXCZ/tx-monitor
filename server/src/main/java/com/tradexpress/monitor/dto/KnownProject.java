package com.tradexpress.monitor.dto;

/** The project a key belongs to, with what is needed to accept its data. */
public record KnownProject(long id, boolean storeLogs) {}
