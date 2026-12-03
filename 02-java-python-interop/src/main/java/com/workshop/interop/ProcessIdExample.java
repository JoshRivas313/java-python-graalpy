package com.workshop.interop;

import org.graalvm.polyglot.Context;

/** Embedded means one process: Java and Python report the same PID. */
public class ProcessIdExample {
    public static void main(String[] args) {
        long javaPid = ProcessHandle.current().pid();
        try (Context context = Context.create("python")) {
            long pythonPid = context.eval("python", "import os\nos.getpid()").asLong();
            System.out.println("Java   PID = " + javaPid);
            System.out.println("Python PID = " + pythonPid);
            System.out.println("same process? " + (javaPid == pythonPid));
            if (javaPid != pythonPid) {
                System.exit(1);
            }
        }
    }
}
