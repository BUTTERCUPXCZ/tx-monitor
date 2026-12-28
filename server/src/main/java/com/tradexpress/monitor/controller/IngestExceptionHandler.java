package com.tradexpress.monitor.controller;

import com.google.protobuf.CodedOutputStream;
import com.tradexpress.monitor.exception.IngestException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers refused requests with the OTLP "Status" message, in the format of the request. */
@RestControllerAdvice(assignableTypes = OtlpController.class)
public class IngestExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(IngestExceptionHandler.class);
  private static final int STATUS_MESSAGE_FIELD = 2;

  @ExceptionHandler
  ResponseEntity<byte[]> handle(IngestException e, HttpServletRequest request) throws IOException {
    if (e.status().is5xxServerError()) {
      log.warn("Ingest is unavailable: {}", e.getCause() == null ? "" : e.getCause().toString());
    }
    String type = String.valueOf(request.getContentType());
    boolean protobuf = type.startsWith(OtlpController.PROTOBUF.toString());
    var response = ResponseEntity.status(e.status());
    if (e.retryAfterSeconds() > 0) {
      response.header(HttpHeaders.RETRY_AFTER, Long.toString(e.retryAfterSeconds()));
    }
    return response
        .contentType(protobuf ? OtlpController.PROTOBUF : MediaType.APPLICATION_JSON)
        .body(protobuf ? protobufStatus(e.getMessage()) : jsonStatus(e.getMessage()));
  }

  private static byte[] protobufStatus(String message) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    CodedOutputStream out = CodedOutputStream.newInstance(bytes);
    out.writeString(STATUS_MESSAGE_FIELD, message);
    out.flush();
    return bytes.toByteArray();
  }

  /** Messages are fixed texts from {@link IngestException}, so no escaping is needed. */
  private static byte[] jsonStatus(String message) {
    return ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
  }
}
