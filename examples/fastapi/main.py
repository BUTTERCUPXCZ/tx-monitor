"""Fails on purpose, in the ways a real service does."""

import logging
import random
import time

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from opentelemetry import trace
from opentelemetry.trace import SpanKind, StatusCode

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("sample")
tracer = trace.get_tracer("sample")

app = FastAPI()
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5180"],
    allow_headers=["traceparent"],
)


@app.get("/duty")
def duty() -> float:
    """Raise an unhandled error."""
    rates: dict[str, float] = {}
    return rates["8528.52"]


@app.get("/slow")
def slow() -> str:
    """Answer usually fast and sometimes slowly, as an overloaded service."""
    overloaded = random.randrange(4) == 0
    if overloaded:
        logger.warning("The duty service is overloaded, this will take longer")
    time.sleep(1.5 if overloaded else random.uniform(0.05, 0.4))
    logger.info("Calculated the duty for the customer maria@example.com")
    return "This took a while"


@app.get("/assistant")
def assistant() -> str:
    """Report a call of an AI model as AI libraries do. No model is really called."""
    with tracer.start_as_current_span("chat sample-model", kind=SpanKind.CLIENT) as span:
        span.set_attributes(
            {
                "gen_ai.operation.name": "chat",
                "gen_ai.provider.name": "sample",
                "gen_ai.request.model": random.choice(["sample-large", "sample-small"]),
                "gen_ai.input.messages": "What is the duty for maria@example.com?",
            }
        )
        time.sleep(random.uniform(0.3, 1.2))
        if random.randrange(5) == 0:
            span.set_status(StatusCode.ERROR)
            return "The model did not answer"
        span.set_attribute("gen_ai.usage.input_tokens", random.randrange(200, 2_000))
        span.set_attribute("gen_ai.usage.output_tokens", random.randrange(50, 600))
    return "The model answered"


@app.get("/logged")
def logged() -> str:
    """Handle an error and log it."""
    try:
        int("not a number")
    except ValueError:
        logger.exception("Could not read the weight")
    return "The app handled the error and logged it"
