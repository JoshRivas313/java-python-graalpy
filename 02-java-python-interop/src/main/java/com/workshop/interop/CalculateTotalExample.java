package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/**
 * Define a Python function inside Java (as text), keep a reference to it
 * and call it with execute(). No external .py file is needed.
 *
 * <p>Salida esperada:
 * <pre>
 * calculate_total(2500, 2) = 5000
 * </pre>
 */
public class CalculateTotalExample {
    public static void main(String[] args) {
        // 1) Abrimos la "habitacion" de Python. El try la cierra solo al terminar.
        try (Context context = Context.create("python")) {

            // 2) PREPARACION (una vez): escribimos la funcion en Python, como texto, dentro de Java.
            //    eval le ensena a Python la funcion; todavia no calcula nada.
            context.eval("python", """
                    def calculate_total(price, quantity):
                        return price * quantity
                    """);

            // 3) Pedimos la funcion por su nombre (getBindings = lo que Python tiene definido).
            Value calculateTotal = context.getBindings("python").getMember("calculate_total");

            // 4) USO (las veces que haga falta): execute envia 2500 y 2, y asInt abre el Value.
            int total = calculateTotal.execute(2500, 2).asInt();
            System.out.println("calculate_total(2500, 2) = " + total);
        }
    }
}
