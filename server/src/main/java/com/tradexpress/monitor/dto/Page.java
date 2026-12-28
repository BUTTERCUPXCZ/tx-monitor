package com.tradexpress.monitor.dto;

import java.util.List;

public record Page<T>(List<T> items, long total) {}
