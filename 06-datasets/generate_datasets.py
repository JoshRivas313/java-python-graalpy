"""Generate synthetic sales datasets with a fixed seed (stdlib only).

Usage: python generate_datasets.py [--oversized]
Files are written next to this script. Data is fully synthetic.
--oversized also writes sales-oversized.csv (~11 MiB, git-ignored) to test the 10 MiB upload limit.
"""
import random
import sys
from pathlib import Path

HERE = Path(__file__).parent
SEED = 20260101
PRODUCTS = {  # product -> unit price
    "Laptop": 2500, "Monitor": 800, "Keyboard": 120, "Mouse": 50,
    "Headset": 90, "Webcam": 70, "USB": 25, "Dock": 180, "Tablet": 600, "Printer": 320,
}
HEADER = "product,quantity,price\n"


def write(name, text):
    (HERE / name).write_text(text, encoding="utf-8", newline="\n")


def clean_rows(rng, n, vary_price=False):
    """vary_price: +-20% around the list price, so exact duplicates stay rare (larger files)."""
    names = list(PRODUCTS)
    rows = []
    for _ in range(n):
        p = rng.choice(names)
        price = f"{PRODUCTS[p] * rng.uniform(0.8, 1.2):.2f}" if vary_price else PRODUCTS[p]
        rows.append((p, rng.randint(1, 20), price))
    return rows


def dirty_dataset(n, seed):
    """~3% exact duplicates, ~3% invalid (empty/non numeric/negative) rows."""
    rng = random.Random(seed)
    lines = []
    for p, q, price in clean_rows(rng, n, vary_price=True):
        r = rng.random()
        if r < 0.015:
            lines.append(f"{p},,{price}")
        elif r < 0.03:
            lines.append(f"{p},abc,{price}")
        else:
            lines.append(f"{p},{q},{price}")
        if r > 0.97:
            lines.append(lines[-1])  # exact duplicate of previous row
    return HEADER + "\n".join(lines) + "\n"


def main():
    write("sales-valid.csv", HEADER + "".join(
        f"{p},{q},{pr}\n" for p, q, pr in clean_rows(random.Random(SEED), 10, vary_price=True)))
    write("sales-dirty.csv", HEADER + "Laptop,2,2500\nMouse,5,50\nMouse,5,50\n"
          "Teclado,,120\nMonitor,abc,800\nUSB,3,25\n")
    write("sales-empty.csv", "")
    write("sales-invalid.csv", "name,amount\nLaptop,2500\nMouse,50\n")
    write("sales-negative.csv", HEADER + "Laptop,-2,2500\nMouse,5,-50\nUSB,3,25\n")
    for label, n in (("1k", 1_000), ("10k", 10_000), ("100k", 100_000)):
        write(f"sales-{label}.csv", dirty_dataset(n, SEED + n))
    if "--oversized" in sys.argv:
        write("sales-oversized.csv", dirty_dataset(900_000, SEED))


if __name__ == "__main__":
    main()
