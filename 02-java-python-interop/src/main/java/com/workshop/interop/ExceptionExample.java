package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

/**
 * Python errors arrive in Java as PolyglotException. The Python function is
 * defined inside Java (as text); no external .py file is needed.
 *
 * <p>Salida esperada:
 * <pre>
 * Python error caught: ValueError: quantity must not be negative
 * is guest exception? true
 * </pre>
 */
public class ExceptionExample {
    public static void main(String[] args) {
        // El try-with-resources cierra el Context aunque haya un error.
        try (Context context = Context.create("python")) {

            // 1) Una funcion de Python que lanza un ValueError si la cantidad es negativa.
            context.eval("python", """
                    def fail_on_negative(quantity):
                        if quantity < 0:
                            raise ValueError("quantity must not be negative")
                        return quantity
                    """);
            Value fail = context.getBindings("python").getMember("fail_on_negative");

            try {
                // 2) Llamamos con -1: Python lanza el error.
                fail.execute(-1);
            } catch (PolyglotException e) {
                // 3) El error de Python llega a Java como PolyglotException.
                //    isGuestException distingue un error de Python de un fallo del anfitrion.
                if (!e.isGuestException()) {
                    throw e; // not a Python error: never hide unexpected failures
                }
                System.out.println("Python error caught: " + e.getMessage());
                System.out.println("is guest exception? " + e.isGuestException());
            }
        }
    }
}
