package com.workshop.interop;

import org.graalvm.polyglot.Context;

/** Create a Context, run Python, close the Context. */
public class HelloPython {
    public static void main(String[] args) {
        // try-with-resources closes the Context (and frees the Python runtime)
        try (Context context = Context.create("python")) {
            context.eval("python", "print('Hello from Python, running inside the JVM!')");
        }
    }
}
