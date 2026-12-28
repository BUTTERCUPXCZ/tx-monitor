package com.tradexpress.monitor.dto;

/** How many errors were accepted, and how many were refused by the rate limit. */
public record IngestResult(int accepted, int rejected) {}
