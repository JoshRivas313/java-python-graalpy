package com.databridge.service;

import com.databridge.exception.PythonExecutionException;
import com.databridge.runtime.GraalPyExecutor;
import com.databridge.validation.ValidatedCsv;
import org.graalvm.polyglot.Value;
import org.springframework.stereotype.Service;

@Service
public class CsvCleanupService {
    private final GraalPyExecutor python;

    public CsvCleanupService(GraalPyExecutor python) {
        this.python = python;
    }

    /** Returns the cleaned CSV text (UTF-8). */
    public String clean(ValidatedCsv csv) {
        try {
            return python.invoke("csv_cleaner", "clean", Value::asString, csv.content());
        } catch (PythonExecutionException e) {
            throw e.asInvalidCsv().<RuntimeException>map(invalid -> invalid).orElse(e);
        }
    }
}
