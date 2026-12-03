import java

ArrayList = java.type("java.util.ArrayList")
HashMap = java.type("java.util.HashMap")
Collections = java.type("java.util.Collections")

prices = ArrayList()
for p in (2500, 50, 25):
    prices.add(p)
Collections.sort(prices)
print("sorted:", [prices.get(i) for i in range(prices.size())])
print("total :", sum(prices))          # Java list is iterable from Python

stock = HashMap()
stock.put("Laptop", 3)
stock.put("Mouse", 40)
for key in sorted(stock.keySet()):
    print(key, "->", stock.get(key))
print("contains Mouse?", stock.containsKey("Mouse"))
