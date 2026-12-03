# Which Python is really running this file?
import os
import platform
import sys

print("implementation :", sys.implementation.name)
print("version        :", sys.version.split()[0])
print("full version   :", sys.version.replace("\n", " "))
print("platform       :", sys.platform)
print("machine        :", platform.machine())
print("pid            :", os.getpid())
print("graalpy?       :", sys.implementation.name == "graalpy")
