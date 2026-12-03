package com.workshop.interop;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/** Load a Python function, keep a reference, call it with execute(). */
public class FunctionExample {
    public static void main(String[] args) throws IOException {
        try (Context context = Context.create("python")) {
            context.eval("python", readResource("/python/sales.py"));

            Value calculateTotal = context.getBindings("python").getMember("calculate_total");
            System.out.println("is executable? " + calculateTotal.canExecute());

            Value result = calculateTotal.execute(2500, 2);
            System.out.println("calculate_total(2500, 2) = " + result.asInt());

            Value discounted = context.getBindings("python")
                    .getMember("apply_discount").execute(5000, 10);
            System.out.println("apply_discount(5000, 10) = " + discounted.asDouble());
        }
    }

    static String readResource(String path) throws IOException {
        try (InputStream in = FunctionExample.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
