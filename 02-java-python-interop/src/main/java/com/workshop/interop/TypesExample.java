package com.workshop.interop;

import java.util.List;
import java.util.Map;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Value;

/** How common types cross the Java/Python boundary. */
public class TypesExample {
    public static void main(String[] args) {
        // Least privilege: only list and map access for host objects.
        HostAccess access = HostAccess.newBuilder()
                .allowListAccess(true)
                .allowMapAccess(true)
                .build();
        try (Context context = Context.newBuilder("python").allowHostAccess(access).build()) {
            Value b = context.getBindings("python");

            // Numbers
            System.out.println("int   : " + context.eval("python", "7 // 2").asInt());
            System.out.println("float : " + context.eval("python", "7 / 2").asDouble());
            // Strings
            System.out.println("str   : " + context.eval("python", "'ab'.upper()").asString());
            // Booleans
            System.out.println("bool  : " + context.eval("python", "3 > 2").asBoolean());
            // Null (None)
            // Note: eval of a top-level None yields the module, so get None from a function call.
            Value none = context.eval("python", "lambda: None").execute();
            System.out.println("None  : isNull=" + none.isNull());
            b.putMember("fromJava", (Object) null);
            System.out.println("null  : Python sees None? " + context.eval("python", "fromJava is None").asBoolean());

            // Java collections used from Python
            b.putMember("prices", List.of(2500, 50, 25));
            b.putMember("stock", Map.of("Laptop", 3));
            System.out.println("sum(prices)   : " + context.eval("python", "sum(prices)").asInt());
            System.out.println("stock['Laptop']: " + context.eval("python", "stock['Laptop']").asInt());

            // Python collections read from Java
            Value dict = context.eval("python", "{'product': 'Mouse', 'qty': 5}");
            System.out.println("dict entries    : " + dict.getHashSize());
            System.out.println("dict['product'] : " + dict.getHashValue("product").asString());
        }
    }
}
