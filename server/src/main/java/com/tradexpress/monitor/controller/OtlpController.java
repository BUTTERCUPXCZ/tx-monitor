package com.tradexpress.monitor.controller;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.dto.KnownProject;
import com.tradexpress.monitor.dto.RawError;
import com.tradexpress.monitor.dto.Signal;
import com.tradexpress.monitor.exception.IngestException;
import com.tradexpress.monitor.service.ArrivalTracker;
import com.tradexpress.monitor.service.ErrorExtractor;
import com.tradexpress.monitor.service.IngestService;
import com.tradexpress.monitor.service.LogIngestService;
import com.tradexpress.monitor.service.MetricIngestService;
import com.tradexpress.monitor.service.OtlpDecoder;
import com.tradexpress.monitor.service.ProjectKeyService;
import com.tradexpress.monitor.service.SpanIngestService;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceResponse;
import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceResponse;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** The standard OTLP/HTTP paths. Logs are kept only if the project turned them on. */
@RestController
@Profile("api")
public class OtlpController {
  static final String KEY_HEADER = "x-tx-monitor-key";
  static final MediaType PROTOBUF = MediaType.parseMediaType("application/x-protobuf");
  private static final String LIMIT_MESSAGE = "Some data was over the limit";

  private final ProjectKeyService keys;
  private final OtlpDecoder decoder;
  private final ErrorExtractor extractor;
  private final IngestService ingest;
  private final SpanIngestService spans;
  private final LogIngestService logs;
  private final MetricIngestService metrics;
  private final ArrivalTracker arrivals;

  public OtlpController(
      ProjectKeyService keys,
      OtlpDecoder decoder,
      ErrorExtractor extractor,
      IngestService ingest,
      SpanIngestService spans,
      LogIngestService logs,
      MetricIngestService metrics,
      ArrivalTracker arrivals) {
    this.keys = keys;
    this.decoder = decoder;
    this.extractor = extractor;
    this.ingest = ingest;
    this.spans = spans;
    this.logs = logs;
    this.metrics = metrics;
    this.arrivals = arrivals;
  }

  @PostMapping("/v1/logs")
  public ResponseEntity<byte[]> logs(HttpServletRequest request) throws IOException {
    KnownProject project = keys.require(request.getHeader(KEY_HEADER));
    boolean json = isJson(request);
    var body = ExportLogsServiceRequest.newBuilder();
    decode(request, json, body);
    ExportLogsServiceRequest records = body.build();
    // Errors go first: they matter more than logs.
    int rejected = errors(project.id(), extractor.fromLogs(records, json));
    rejected += logs.ingest(project, records, json).rejected();
    if (records.getResourceLogsCount() > 0) {
      arrivals.arrived(project.id(), Signal.LOGS);
    }
    var response = ExportLogsServiceResponse.newBuilder();
    if (rejected > 0) {
      response
          .getPartialSuccessBuilder()
          .setRejectedLogRecords(rejected)
          .setErrorMessage(LIMIT_MESSAGE);
    }
    return reply(response.build(), json);
  }

  @PostMapping("/v1/traces")
  public ResponseEntity<byte[]> traces(HttpServletRequest request) throws IOException {
    long projectId = keys.require(request.getHeader(KEY_HEADER)).id();
    boolean json = isJson(request);
    var body = ExportTraceServiceRequest.newBuilder();
    decode(request, json, body);
    ExportTraceServiceRequest traces = body.build();
    // Errors go first: they matter more than performance data.
    int rejected = errors(projectId, extractor.fromTraces(traces, json));
    rejected += spans.ingest(projectId, traces, json).rejected();
    if (traces.getResourceSpansCount() > 0) {
      arrivals.arrived(projectId, Signal.REQUESTS);
    }
    var response = ExportTraceServiceResponse.newBuilder();
    if (rejected > 0) {
      response.getPartialSuccessBuilder().setRejectedSpans(rejected).setErrorMessage(LIMIT_MESSAGE);
    }
    return reply(response.build(), json);
  }

  @PostMapping("/v1/metrics")
  public ResponseEntity<byte[]> metrics(HttpServletRequest request) throws IOException {
    long projectId = keys.require(request.getHeader(KEY_HEADER)).id();
    boolean json = isJson(request);
    var body = ExportMetricsServiceRequest.newBuilder();
    decode(request, json, body);
    int rejected = metrics.ingest(projectId, body.build()).rejected();
    if (body.getResourceMetricsCount() > 0) {
      arrivals.arrived(projectId, Signal.METRICS);
    }
    var response = ExportMetricsServiceResponse.newBuilder();
    if (rejected > 0) {
      response
          .getPartialSuccessBuilder()
          .setRejectedDataPoints(rejected)
          .setErrorMessage(LIMIT_MESSAGE);
    }
    return reply(response.build(), json);
  }

  /** Returns how many were refused. */
  private int errors(long projectId, List<RawError> errors) {
    IngestResult result = ingest.ingest(projectId, errors);
    if (result.accepted() > 0) {
      arrivals.arrived(projectId, Signal.ERRORS);
    }
    return result.rejected();
  }

  private void decode(HttpServletRequest request, boolean json, Message.Builder builder)
      throws IOException {
    String encoding = request.getHeader(HttpHeaders.CONTENT_ENCODING);
    decoder.decode(request.getInputStream(), encoding, json, builder);
  }

  static boolean isJson(HttpServletRequest request) {
    MediaType type;
    try {
      type = MediaType.parseMediaType(String.valueOf(request.getContentType()));
    } catch (IllegalArgumentException e) {
      throw IngestException.unsupportedType();
    }
    if (MediaType.APPLICATION_JSON.isCompatibleWith(type)) {
      return true;
    }
    if (PROTOBUF.isCompatibleWith(type)) {
      return false;
    }
    throw IngestException.unsupportedType();
  }

  private static ResponseEntity<byte[]> reply(Message message, boolean json)
      throws InvalidProtocolBufferException {
    byte[] body =
        json
            ? JsonFormat.printer().print(message).getBytes(StandardCharsets.UTF_8)
            : message.toByteArray();
    return ResponseEntity.ok().contentType(json ? MediaType.APPLICATION_JSON : PROTOBUF).body(body);
  }
}
