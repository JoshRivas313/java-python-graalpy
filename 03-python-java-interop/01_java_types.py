# Python asks the host for Java classes with java.type(). Only allowed classes resolve.
import java

ArrayList = java.type("java.util.ArrayList")
items = ArrayList()
items.add("Python")
items.add("Java")
print("size:", items.size())

Math = java.type("java.lang.Math")
print("Math.max(3, 7) =", Math.max(3, 7))

# Least privilege: this class is NOT in the host allow-list.
try:
    java.type("java.io.File")
    print("java.io.File: ALLOWED (unexpected!)")
except Exception as e:
    print("java.io.File: blocked ->", type(e).__name__)
