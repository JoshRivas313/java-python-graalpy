package com.databridge.service;

import com.databridge.dto.response.RuntimeResponse;
import com.databridge.runtime.GraalPyExecutor;
import org.graalvm.polyglot.Value;
import org.springframework.stereotype.Service;

@Service
public class RuntimeService {
    private final GraalPyExecutor python;

    public RuntimeService(GraalPyExecutor python) {
        this.python = python;
    }

    public RuntimeResponse describe() {
        long javaPid = ProcessHandle.current().pid();
        return python.invoke("runtime_info", "runtime_info", info -> toResponse(info, javaPid));
    }

    private static RuntimeResponse toResponse(Value info, long javaPid) {
        long pythonPid = info.getHashValue("pid").asLong();
        return new RuntimeResponse(
                info.getHashValue("implementation").asString(),
                info.getHashValue("pythonVersion").asString(),
                info.getHashValue("pandasVersion").asString(),
                System.getProperty("java.version"),
                javaPid, pythonPid,
                false /* TODO 5: embedded is true when javaPid equals pythonPid */);
    }
}
