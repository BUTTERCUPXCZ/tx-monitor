package com.tradexpress.monitor.service;

import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads OTLP attributes as plain texts. */
final class OtlpAttributes {
  private OtlpAttributes() {}

  static Map<String, String> merge(Map<String, String> first, Map<String, String> second) {
    Map<String, String> merged = new HashMap<>(first);
    merged.putAll(second);
    return merged;
  }

  static Map<String, String> strings(List<KeyValue> attributes) {
    Map<String, String> result = new HashMap<>();
    for (KeyValue attribute : attributes) {
      String value = text(attribute.getValue());
      if (value != null) {
        result.put(attribute.getKey(), value);
      }
    }
    return result;
  }

  /** Lists, maps and bytes are skipped: nothing we keep uses them. */
  static String text(AnyValue value) {
    return switch (value.getValueCase()) {
      case STRING_VALUE -> value.getStringValue();
      case INT_VALUE -> Long.toString(value.getIntValue());
      case DOUBLE_VALUE -> Double.toString(value.getDoubleValue());
      case BOOL_VALUE -> Boolean.toString(value.getBoolValue());
      default -> null;
    };
  }
}
