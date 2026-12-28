package com.tradexpress.monitor.dto;

import java.util.List;

/** Values the issue list can be filtered by. */
public record FilterOptions(List<String> environments, List<String> releases) {}
