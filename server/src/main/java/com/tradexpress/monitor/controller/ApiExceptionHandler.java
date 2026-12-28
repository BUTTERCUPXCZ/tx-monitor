package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.exception.AccountException;
import com.tradexpress.monitor.exception.NotFoundException;
import com.tradexpress.monitor.exception.TelemetryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Answers with the standard problem format. Database texts are never sent to the client. */
@RestControllerAdvice(
    assignableTypes = {
      AccountController.class,
      AiController.class,
      AlertController.class,
      DashboardController.class,
      IssueController.class,
      LogController.class,
      MetricController.class,
      PerformanceController.class,
      ProjectController.class,
      UptimeController.class
    })
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler
  ProblemDetail notFound(NotFoundException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail refused(AccountException e) {
    return ProblemDetail.forStatusAndDetail(e.status(), e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail unavailable(TelemetryException e) {
    log.warn("ClickHouse is unavailable: {}", e.getMessage());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE,
        "Performance data, logs and metrics are not available right now");
  }

  @ExceptionHandler
  ProblemDetail conflict(DataIntegrityViolationException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The name is already in use");
  }
}
