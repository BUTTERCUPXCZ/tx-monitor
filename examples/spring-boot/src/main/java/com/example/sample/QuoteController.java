package com.example.sample;

import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Fails on purpose, in the ways a real service does. */
@RestController
@CrossOrigin(origins = "http://localhost:5180", allowedHeaders = "traceparent")
public class QuoteController {
  private static final Logger log = LoggerFactory.getLogger(QuoteController.class);

  @GetMapping("/quote")
  public String quote() {
    throw new IllegalStateException("No rate for route CN-PH");
  }

  /** Usually fast, sometimes slow, as an overloaded service. */
  @GetMapping("/slow")
  public String slow() throws InterruptedException {
    boolean overloaded = ThreadLocalRandom.current().nextInt(4) == 0;
    if (overloaded) {
      log.warn("The rate service is overloaded, this will take longer");
    }
    Thread.sleep(overloaded ? 1500 : ThreadLocalRandom.current().nextInt(50, 400));
    log.info("Calculated a rate for the customer maria@example.com");
    return "This took a while";
  }

  @GetMapping("/logged")
  public String logged() {
    try {
      Integer.parseInt("not a number");
    } catch (NumberFormatException e) {
      log.error("Could not read the weight", e);
    }
    return "The app handled the error and logged it";
  }
}
