"""Fails on purpose, in the ways a real service does."""

import logging

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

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


@app.get("/logged")
def logged() -> str:
    """Handle an error and log it."""
    try:
        int("not a number")
    except ValueError:
        logger.exception("Could not read the weight")
    return "The app handled the error and logged it"
