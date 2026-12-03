import java

# Static method
Math = java.type("java.lang.Math")
print("Math.floorMod(-7, 3) =", Math.floorMod(-7, 3))

# Instance methods and chaining
StringBuilder = java.type("java.lang.StringBuilder")
sb = StringBuilder()
sb.append("Graal").append("Py").append("!")
print("builder:", sb.toString(), "length:", sb.length())

# Immutable Java object
LocalDate = java.type("java.time.LocalDate")
day = LocalDate.of(2026, 1, 31)
print("plusDays(1):", day.plusDays(1).toString())
