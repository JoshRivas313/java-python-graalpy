# Plain-Python sales functions. The same idea is reused later from Java.
def calculate_total(price, quantity):
    return price * quantity


def apply_discount(total, percent):
    return round(total * (1 - percent / 100), 2)


if __name__ == "__main__":
    sales = [("Laptop", 2500, 2), ("Mouse", 50, 5), ("USB", 25, 3)]
    grand_total = 0
    for product, price, quantity in sales:
        total = calculate_total(price, quantity)
        grand_total += total
        print(f"{product:<8} {quantity} x {price:>5} = {total:>6}")
    assert grand_total == 5325, grand_total
    print("grand total:", grand_total)
    print("with 10% discount:", apply_discount(grand_total, 10))
