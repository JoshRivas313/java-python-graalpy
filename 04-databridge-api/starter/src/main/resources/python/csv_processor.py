"""Shared sales CSV rules. Analysis and cleanup both use process().

Illustrative workshop rules, not accounting rules:
  * duplicate  = row identical in product, quantity and price (after trimming); first one is kept
  * invalid    = empty product, quantity not an integer >= 1, price not a finite number >= 0
  * invalid rows are counted AFTER duplicates are removed
"""
import io
import warnings

import numpy as np
import pandas as pd

REQUIRED_COLUMNS = ["product", "quantity", "price"]
MAX_FIELD_LENGTH = 256


class InvalidCsvError(ValueError):
    """Structure problem. Message format: '<CODE>|<detail>' (parsed by Java)."""

    def __init__(self, detail, code="INVALID_CSV_STRUCTURE"):
        super().__init__(f"{code}|{detail}")


def _read(text):
    try:
        with warnings.catch_warnings():
            # rows longer than the header would silently lose data: treat as an error
            warnings.simplefilter("error", pd.errors.ParserWarning)
            df = pd.read_csv(io.StringIO(text), dtype=str, keep_default_na=False,
                             index_col=False, on_bad_lines="error")
    except (pd.errors.ParserError, pd.errors.ParserWarning, pd.errors.EmptyDataError):
        raise InvalidCsvError("The file is not a well-formed CSV")
    df = df.fillna("")
    df.columns = [str(c).strip().lower() for c in df.columns]
    missing = [c for c in REQUIRED_COLUMNS if c not in df.columns]
    if missing:
        raise InvalidCsvError("Required columns are missing: " + ", ".join(missing))
    df = df[REQUIRED_COLUMNS].apply(lambda col: col.str.strip())
    if df.apply(lambda col: col.str.len().max() if len(col) else 0).max() > MAX_FIELD_LENGTH:
        raise InvalidCsvError(f"A field is longer than {MAX_FIELD_LENGTH} characters")
    return df


def process(text):
    """Return (clean_df, stats). clean_df has product, quantity, price, amount."""
    df = _read(text)
    original = len(df)

    # TODO 4 (pandas): flag rows identical to an earlier row (the first one is kept).
    # Hint: df.duplicated() returns a boolean Series.
    duplicated = pd.Series(False, index=df.index)
    duplicates = int(duplicated.sum())
    df = df[~duplicated].copy()

    quantity = pd.to_numeric(df["quantity"], errors="coerce")
    price = pd.to_numeric(df["price"], errors="coerce")
    valid = (
        (df["product"] != "")
        & np.isfinite(quantity) & (quantity >= 1) & (quantity % 1 == 0)
        & np.isfinite(price) & (price >= 0)
    )
    invalid = int((~valid).sum())

    clean = pd.DataFrame({
        "product": df.loc[valid, "product"],
        "quantity": quantity[valid].astype("int64"),
        "price": price[valid].astype("float64"),
    }).reset_index(drop=True)
    clean["amount"] = (clean["quantity"] * clean["price"]).round(2)

    total = round(float(clean["amount"].sum()), 2)
    if len(clean):
        by_product = clean.groupby("product")["amount"].sum().reset_index()
        top = by_product.sort_values(["amount", "product"], ascending=[False, True]).iloc[0]["product"]
        average = round(total / len(clean), 2)
    else:  # no valid rows: neutral values, never NaN/Infinity
        top, average = None, 0.0

    stats = {
        "summary": {"originalRows": original, "validRows": len(clean),
                    "removedRows": original - len(clean)},
        "quality": {"duplicateRows": duplicates, "invalidRows": invalid},
        "analytics": {"totalSales": total, "averageSale": average, "topProduct": top},
    }
    return clean, stats
