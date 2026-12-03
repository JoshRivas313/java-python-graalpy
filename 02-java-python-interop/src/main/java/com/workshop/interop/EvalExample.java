package com.workshop.interop;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

/** eval() returns the value of the last expression as a polyglot Value. */
public class EvalExample {
    public static void main(String[] args) {
        try (Context context = Context.create("python")) {
            Value sum = context.eval("python", "10 + 20");
            System.out.println("10 + 20 = " + sum.asInt());

            Value text = context.eval("python", "'graal' + 'py'");
            System.out.println("text = " + text.asString());

            Value list = context.eval("python", "[x * x for x in range(5)]");
            System.out.println("list size = " + list.getArraySize());
            System.out.println("list[4] = " + list.getArrayElement(4).asInt());
        }
    }
}
