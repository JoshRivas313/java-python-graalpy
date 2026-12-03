# Python side of the Java <-> Python examples.
def calculate_total(price, quantity):
    return price * quantity


def apply_discount(total, percent):
    return round(total * (1 - percent / 100), 2)


def fail_on_negative(quantity):
    if quantity < 0:
        raise ValueError("quantity must not be negative")
    return quantity
