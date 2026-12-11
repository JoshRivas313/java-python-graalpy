package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

public class EvalExample {
    public static void main(String[] args) {
        // 1) Abrimos la "habitación" de Python. El try la cierra solo al terminar.
        try (Context context = Context.create("python")) {

            // 2) Le mandamos código Python como texto. Vuelve envuelto en un Value.
            Value sum = context.eval("python", "10 + 20");

            // 3) Convertimos ese Value en un entero de Java y lo imprimimos.
            System.out.println("10 + 20 = " + sum.asInt());

            // 4) Lo mismo con texto: Python une los dos textos, Java lo lee como String.
            Value text = context.eval("python", "'graal' + 'py'");
            System.out.println("text = " + text.asString());

            // 5) Python crea una lista [0, 1, 4, 9, 16]. Java la trata como arreglo.
            Value list = context.eval("python", "[x * x for x in range(5)]");
            System.out.println("list size = " + list.getArraySize());            // 5 elementos
            System.out.println("list[4] = " + list.getArrayElement(4).asInt());  // el último: 16
        }
    }
}
