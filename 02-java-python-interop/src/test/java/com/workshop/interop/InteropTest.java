package com.workshop.interop;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Real GraalPy contexts, no mocks. */
class InteropTest {
    private Context context;

    @BeforeEach
    void setUp() throws IOException {
        context = Context.create("python");
        context.eval("python", FunctionExampleSolution.readResource("/python/sales.py"));
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void javaCallsPythonFunction() {
        Value f = context.getBindings("python").getMember("calculate_total");
        assertEquals(5000, f.execute(2500, 2).asInt());
    }

    @Test
    void bindingsShareVariables() {
        context.getBindings("python").putMember("price", 50);
        assertEquals(250, context.eval("python", "price * 5").asInt());
    }

    @Test
    void pythonExceptionBecomesPolyglotException() {
        Value f = context.getBindings("python").getMember("fail_on_negative");
        PolyglotException e = assertThrows(PolyglotException.class, () -> f.execute(-1));
        assertTrue(e.isGuestException());
        assertTrue(e.getMessage().contains("ValueError"));
    }

    @Test
    void javaAndPythonSharePid() {
        long python = context.eval("python", "import os\nos.getpid()").asLong();
        assertEquals(ProcessHandle.current().pid(), python);
    }

    @Test
    void closedContextRejectsUse() {
        Context other = Context.create("python");
        other.close();
        assertThrows(IllegalStateException.class, () -> other.eval("python", "1"));
    }
}
