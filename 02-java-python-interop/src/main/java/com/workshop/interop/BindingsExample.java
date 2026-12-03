package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/** Bindings are the global scope of the Python context. */
public class BindingsExample {
    public static void main(String[] args) {
        try (Context context = Context.create("python")) {
            Value bindings = context.getBindings("python");

            // Java -> Python
            bindings.putMember("price", 2500);
            bindings.putMember("quantity", 2);
            context.eval("python", "total = price * quantity");

            // Python -> Java
            System.out.println("total = " + bindings.getMember("total").asInt());
            System.out.println("has 'total'? " + bindings.hasMember("total"));
        }
    }
}
