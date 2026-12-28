package com.tradexpress.monitor.service;

import java.util.Map;
import java.util.Set;

/**
 * Recognises calls of AI models by the OpenTelemetry attributes that start with "gen_ai". Prompts
 * and answers are in other attributes, which are never read here.
 */
record ModelCall(String operation, String model) {
  /** Work around the calls, such as an agent, that would count the same call twice. */
  private static final Set<String> AROUND_CALLS =
      Set.of("create_agent", "execute_tool", "invoke_agent", "invoke_workflow");

  /** Returns null when the span is something else. The attributes went through the filter. */
  static ModelCall of(Map<String, String> attributes) {
    String model =
        AttributeFilter.first(attributes, "gen_ai.request.model", "gen_ai.response.model");
    String operation = attributes.getOrDefault("gen_ai.operation.name", "call");
    return model == null || AROUND_CALLS.contains(operation)
        ? null
        : new ModelCall(operation, model);
  }

  /** Whether a log holds a prompt or an answer, as some AI libraries write them. */
  static boolean isConversation(String eventName) {
    return eventName != null && eventName.startsWith("gen_ai.");
  }
}
