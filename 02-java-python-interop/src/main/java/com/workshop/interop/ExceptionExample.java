package com.workshop.interop;

import java.io.IOException;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

/** Python errors arrive in Java as PolyglotException. */
public class ExceptionExample {
    public static void main(String[] args) throws IOException {
        try (Context context = Context.create("python")) {
            context.eval("python", FunctionExample.readResource("/python/sales.py"));
            Value fail = context.getBindings("python").getMember("fail_on_negative");
            try {
                fail.execute(-1);
            } catch (PolyglotException e) {
                if (!e.isGuestException()) {
                    throw e; // not a Python error: never hide unexpected failures
                }
                System.out.println("Python error caught: " + e.getMessage());
                System.out.println("is guest exception? " + e.isGuestException());
            }
        }
    }
}
