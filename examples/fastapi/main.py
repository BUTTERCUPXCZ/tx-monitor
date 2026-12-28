"""Fails on purpose, in the ways a real service does."""

import logging
import random
import time

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("sample")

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


@app.get("/logged")
def logged() -> str:
    """Handle an error and log it."""
    try:
        int("not a number")
    except ValueError:
        logger.exception("Could not read the weight")
    return "The app handled the error and logged it"
