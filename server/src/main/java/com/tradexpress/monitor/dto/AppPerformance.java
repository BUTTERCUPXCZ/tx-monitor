package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.model.Platform;

/**
 * One app in the list of the performance page.
 *
 * @param kind what was measured: page loads of a browser app, otherwise the requests it answered
 * @param slowestMs 99 of 100 requests are faster; empty without requests
 * @param apdex see {@link PerformanceView.Totals}; empty without requests
 */
public record AppPerformance(
    long projectId,
    String name,
    Platform platform,
    TrafficKind kind,
    long count,
    long failed,
    double perSecond,
    Double slowestMs,
    Double apdex) {}
