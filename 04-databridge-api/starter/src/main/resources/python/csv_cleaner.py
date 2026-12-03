"""Entry point for POST /api/v1/csv-cleanups."""
from csv_processor import process

_FORMULA_PREFIXES = ("=", "+", "-", "@", "\t", "\r")


def _number(value):
    return ("%.2f" % value).rstrip("0").rstrip(".")


def _safe_text(value):
    # Neutralise spreadsheet formula injection in the downloadable CSV.
    return "'" + value if value.startswith(_FORMULA_PREFIXES) else value


def clean(text):
    df, _ = process(text)
    out = df.copy()
    out["product"] = out["product"].map(_safe_text)
    out["price"] = out["price"].map(_number)
    out["amount"] = out["amount"].map(_number)
    return out.to_csv(index=False, lineterminator="\n")
