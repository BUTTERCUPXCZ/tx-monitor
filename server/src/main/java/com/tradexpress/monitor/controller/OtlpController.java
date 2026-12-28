package com.tradexpress.monitor.controller;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.tradexpress.monitor.dto.IngestResult;
import com.tradexpress.monitor.exception.IngestException;
import com.tradexpress.monitor.service.ErrorExtractor;
import com.tradexpress.monitor.service.IngestService;
import com.tradexpress.monitor.service.OtlpDecoder;
import com.tradexpress.monitor.service.ProjectKeyService;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceRequest;
import io.opentelemetry.proto.collector.logs.v1.ExportLogsServiceResponse;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** The standard OTLP/HTTP paths. Only errors are kept; other telemetry is accepted and dropped. */
@RestController
@Profile("api")
public class OtlpController {
  static final String KEY_HEADER = "x-tx-monitor-key";
  static final MediaType PROTOBUF = MediaType.parseMediaType("application/x-protobuf");
  private static final String LIMIT_MESSAGE = "Some errors were over the rate limit";

  private final ProjectKeyService keys;
  private final OtlpDecoder decoder;
  private final ErrorExtractor extractor;
  private final IngestService ingest;

  public OtlpController(
      ProjectKeyService keys, OtlpDecoder decoder, ErrorExtractor extractor, IngestService ingest) {
    this.keys = keys;
    this.decoder = decoder;
    this.extractor = extractor;
    this.ingest = ingest;
  }

  @PostMapping("/v1/logs")
  public ResponseEntity<byte[]> logs(HttpServletRequest request) throws IOException {
    long projectId = keys.requireProjectId(request.getHeader(KEY_HEADER));
    boolean json = isJson(request);
    var body = ExportLogsServiceRequest.newBuilder();
    decode(request, json, body);
    IngestResult result = ingest.ingest(projectId, extractor.fromLogs(body.build(), json));
    var response = ExportLogsServiceResponse.newBuilder();
    if (result.rejected() > 0) {
      response
          .getPartialSuccessBuilder()
          .setRejectedLogRecords(result.rejected())
          .setErrorMessage(LIMIT_MESSAGE);
    }
    return reply(response.build(), json);
  }

  @PostMapping("/v1/traces")
  public ResponseEntity<byte[]> traces(HttpServletRequest request) throws IOException {
    long projectId = keys.requireProjectId(request.getHeader(KEY_HEADER));
    boolean json = isJson(request);
    var body = ExportTraceServiceRequest.newBuilder();
    decode(request, json, body);
    IngestResult result = ingest.ingest(projectId, extractor.fromTraces(body.build(), json));
    var response = ExportTraceServiceResponse.newBuilder();
    if (result.rejected() > 0) {
      response
          .getPartialSuccessBuilder()
          .setRejectedSpans(result.rejected())
          .setErrorMessage(LIMIT_MESSAGE);
    }
    return reply(response.build(), json);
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
