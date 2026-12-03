"""Entry point for POST /api/v1/csv-analyses."""
from csv_processor import process


def analyze(text):
    return process(text)[1]
