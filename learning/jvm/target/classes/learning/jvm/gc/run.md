 mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=allocate

mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=leak -Dexec.jvmArgs="-Xms64m -Xmx64m"

mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=compare