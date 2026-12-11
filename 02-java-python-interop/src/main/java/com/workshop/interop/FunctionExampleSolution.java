package com.workshop.interop;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/**
 * SOLUCION del laboratorio (plantilla: FunctionExample): define Python functions inside Java (as text), keep a
 * reference and call them with execute(). No external .py file is needed.
 *
 * <p>Salida esperada:
 * <pre>
 * is executable? true
 * calculate_total(2500, 2) = 5000
 * apply_discount(5000, 10) = 4500.0
 * </pre>
 */
public class FunctionExampleSolution {
    public static void main(String[] args) {
        try (Context context = Context.create("python")) {

            // 1) Escribimos las funciones en Python, como texto, dentro de Java.
            context.eval("python", """
                    def calculate_total(price, quantity):
                        return price * quantity

                    def apply_discount(total, percent):
                        return round(total * (1 - percent / 100), 2)
                    """);

            // 2) Pedimos calculate_total por su nombre y comprobamos que se puede ejecutar.
            Value calculateTotal = context.getBindings("python").getMember("calculate_total");
            System.out.println("is executable? " + calculateTotal.canExecute());

            Value result = calculateTotal.execute(2500, 2);
            System.out.println("calculate_total(2500, 2) = " + result.asInt());

            // 3) RETO: apply_discount devuelve un decimal (4500.0), asi que se lee con asDouble().
            //    El descuento es un porcentaje: 10, no 0.10.
            Value discounted = context.getBindings("python")
                    .getMember("apply_discount").execute(5000, 10);
            System.out.println("apply_discount(5000, 10) = " + discounted.asDouble());
        }
    }

    /** Lee un recurso del classpath como texto (lo usan las pruebas). */
    static String readResource(String path) throws IOException {
        try (InputStream in = FunctionExampleSolution.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
