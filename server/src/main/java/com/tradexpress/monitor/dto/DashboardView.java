package com.tradexpress.monitor.dto;

import java.util.List;

public record DashboardView(long id, String name, List<Chart> charts) {}
