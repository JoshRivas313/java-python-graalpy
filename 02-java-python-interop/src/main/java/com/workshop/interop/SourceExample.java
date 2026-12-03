package com.workshop.interop;

import java.io.IOException;
import java.net.URL;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;

/**
 * A Source is code plus a name. Giving the script a name makes Python
 * tracebacks and caching meaningful (the same Source can be parsed once).
 */
public class SourceExample {
    public static void main(String[] args) throws IOException {
        URL script = SourceExample.class.getResource("/python/sales.py");
        Source source = Source.newBuilder("python", script).build();
        System.out.println("source name = " + source.getName());

        try (Context context = Context.create("python")) {
            context.eval(source);
            int total = context.getBindings("python")
                    .getMember("calculate_total").execute(50, 5).asInt();
            System.out.println("calculate_total(50, 5) = " + total);
        }
    }
}
