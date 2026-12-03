# Read a dirty CSV and clean it with pandas (same rules DataBridge uses).
import sys
from pathlib import Path

import pandas as pd

default = Path(__file__).resolve().parents[1] / "06-datasets" / "sales-dirty.csv"
path = Path(sys.argv[1]) if len(sys.argv) > 1 else default

df = pd.read_csv(path, dtype=str, keep_default_na=False)
original = len(df)

df = df.apply(lambda col: col.str.strip())
duplicates = int(df.duplicated().sum())
df = df.drop_duplicates()

df["quantity"] = pd.to_numeric(df["quantity"], errors="coerce")
df["price"] = pd.to_numeric(df["price"], errors="coerce")
valid_mask = (df["quantity"] >= 1) & (df["quantity"] % 1 == 0) & (df["price"] >= 0)
invalid = int((~valid_mask).sum())
df = df[valid_mask].copy()
df["amount"] = df["quantity"] * df["price"]

total = float(df["amount"].sum())
print(f"file       : {path.name}")
print(f"original   : {original}")
print(f"duplicates : {duplicates}")
print(f"invalid    : {invalid}")
print(f"valid      : {len(df)}")
print(f"total      : {total}")
print(f"average    : {total / len(df) if len(df) else 0.0}")
print(f"top product: {df.groupby('product')['amount'].sum().idxmax() if len(df) else None}")
