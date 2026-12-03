# Repeat the same work and record each timing.
# Time going down across runs is an observation, NOT proof of JIT compilation:
# caches, imports and lazy initialisation also contribute.
import sys
import time

import pandas as pd

RUNS = int(sys.argv[1]) if len(sys.argv) > 1 else 10
df = pd.DataFrame({"quantity": range(1, 200_001), "price": [25] * 200_000})


def work():
    amount = df["quantity"] * df["price"]
    return float(amount.sum())


print("implementation:", sys.implementation.name)
timings = []
for i in range(1, RUNS + 1):
    start = time.perf_counter()
    result = work()
    ms = (time.perf_counter() - start) * 1000
    timings.append(ms)
    print(f"run {i:>2}: {ms:8.2f} ms  result={result}")
print(f"first={timings[0]:.2f} ms  last={timings[-1]:.2f} ms  min={min(timings):.2f} ms")
