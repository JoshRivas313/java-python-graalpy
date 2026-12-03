# Create and manipulate a DataFrame.
import pandas as pd

df = pd.DataFrame({
    "product": ["Laptop", "Mouse", "USB"],
    "quantity": [2, 5, 3],
    "price": [2500, 50, 25],
})
df["amount"] = df["quantity"] * df["price"]

print(df)
print("total  :", int(df["amount"].sum()))
print("mean   :", float(df["amount"].mean()))
print("top    :", df.loc[df["amount"].idxmax(), "product"])
print("pandas :", pd.__version__)
