package com.workshop.host;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Source;

/**
 * Minimal Java host that runs a Python script which may call Java.
 *
 * Least privilege: Python can look up ONLY the classes listed in ALLOWED.
 * No file, process or native access is granted.
 */
public class ScriptRunner {
    static final Set<String> ALLOWED = Set.of(
            "java.util.ArrayList",
            "java.util.HashMap",
            "java.util.Collections",
            "java.lang.Math",
            "java.lang.StringBuilder",
            "java.time.LocalDate");

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: ScriptRunner <script.py>");
            System.exit(2);
        }
        Path script = Path.of(args[0]);
        try (Context context = Context.newBuilder("python")
                .allowHostAccess(HostAccess.ALL)          // members of allowed classes
                .allowHostClassLookup(ALLOWED::contains)  // which classes exist for Python
                .build()) {
            context.eval(Source.newBuilder("python", Files.readString(script), script.getFileName().toString()).build());
        } catch (PolyglotException e) {
            if (!e.isGuestException()) {
                throw e;
            }
            System.err.println("Python error: " + e.getMessage());
            System.exit(1);
        }
    }
}
