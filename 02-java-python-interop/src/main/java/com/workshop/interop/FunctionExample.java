package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/**
 * PLANTILLA del laboratorio: completa los TODO.
 * La solucion esta en FunctionExampleSolution.
 *
 * <p>Salida esperada cuando la completes:
 * <pre>
 * is executable? true
 * calculate_total(2500, 2) = 5000
 * apply_discount(5000, 10) = 4500.0
 * </pre>
 */
public class FunctionExample {
    public static void main(String[] args) {
        try (Context context = Context.create("python")) {

            // TODO 1: con context.eval("python", """ ... """) escribe dos funciones en Python:
            //   calculate_total(price, quantity)  -> price * quantity
            //   apply_discount(total, percent)    -> round(total * (1 - percent / 100), 2)


            // TODO 2: pide calculate_total con context.getBindings("python").getMember(...)
            //         e imprime canExecute().


            // TODO 3: llamala con execute(2500, 2) y lee el resultado con asInt().


            // TODO 4 (RETO): llama apply_discount con execute(5000, 10)
            //         y lee el resultado con asDouble(). El descuento es 10, no 0.10.

        }
    }
}
