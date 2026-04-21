package learning.jvm.classloader;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HotSwapClassLoaderTest {

    @Test
    void compiles_and_loads_generated_greeter(@TempDir Path tmp) throws Exception {
        Assumptions.assumeTrue(ToolProvider.getSystemJavaCompiler() != null);

        Path javaFile = tmp.resolve("src/hotswap/GeneratedGreeter.java");
        Files.createDirectories(javaFile.getParent());
        HotSwapClassLoader.writeGreeterSource(javaFile, "ct-lab");

        Path outDir = tmp.resolve("out");
        Files.createDirectories(outDir);
        HotSwapClassLoader.compile(javaFile, outDir);

        HotSwapClassLoader loader = new HotSwapClassLoader(ClassLoader.getSystemClassLoader(), outDir);
        Class<?> clazz = loader.loadClass("hotswap.GeneratedGreeter");
        assertEquals("ct-lab", HotSwapClassLoader.invokeGreet(clazz));
    }
}
