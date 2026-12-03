"""Entry point for GET /api/v1/runtime. Values come from the live interpreter."""
import os
import sys

import pandas


def runtime_info():
    return {
        "implementation": sys.implementation.name,
        "pythonVersion": sys.version.split()[0],
        "pandasVersion": pandas.__version__,
        "pid": os.getpid(),
    }
