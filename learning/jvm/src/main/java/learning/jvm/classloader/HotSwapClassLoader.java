package learning.jvm.classloader;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 从指定目录加载已编译 {@code .class} 的自定义类加载器，并演示「同全限定名、不同 ClassLoader」的热替换语义。
 *
 * <p>TARGET 模块三：{@code main} 在临时目录生成 {@code hotswap.GeneratedGreeter} 源码，编译后加载；修改源码再编译，
 * 用<strong>新的</strong> {@link HotSwapClassLoader} 实例加载，得到新的 {@link Class} 对象。</p>
 *
 * <p>运行：</p>
 * <pre>
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.classloader.HotSwapClassLoader
 * </pre>
 *
 * <p>依赖 JDK 自带的 {@link ToolProvider#getSystemJavaCompiler()}（需完整 JDK）。</p>
 */
public final class HotSwapClassLoader extends ClassLoader {

    private final Path classRoot;

    /**
     * @param parent 父加载器（通常 {@link ClassLoader#getSystemClassLoader()}）
     * @param classRoot 编译输出根目录（包含包路径子目录）
     */
    public HotSwapClassLoader(ClassLoader parent, Path classRoot) {
        super(parent);
        this.classRoot = classRoot;
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        Path path = classRoot.resolve(name.replace('.', '/') + ".class");
        if (!Files.exists(path)) {
            throw new ClassNotFoundException(name + " not found under " + classRoot);
        }
        try {
            byte[] bytes = Files.readAllBytes(path);
            return defineClass(name, bytes, 0, bytes.length);
        } catch (IOException e) {
            throw new ClassNotFoundException(name, e);
        }
    }

    /**
     * 演示：编译 v1 → 加载调用 → 覆盖源码为 v2 → 再编译 → 新 ClassLoader 加载。
     *
     * @param args 未使用
     */
    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("hotswap-lab");
        Path srcDir = tmp.resolve("src");
        Path outDir = tmp.resolve("out");
        Files.createDirectories(srcDir.resolve("hotswap"));
        Files.createDirectories(outDir);

        String binaryName = "hotswap.GeneratedGreeter";
        Path javaFile = srcDir.resolve("hotswap/GeneratedGreeter.java");

        writeGreeterSource(javaFile, "v1");
        compile(javaFile, outDir);
        Class<?> c1 = new HotSwapClassLoader(ClassLoader.getSystemClassLoader(), outDir).loadClass(binaryName);
        System.out.println("Round1: " + invokeGreet(c1));

        writeGreeterSource(javaFile, "v2");
        compile(javaFile, outDir);
        Class<?> c2 = new HotSwapClassLoader(ClassLoader.getSystemClassLoader(), outDir).loadClass(binaryName);
        System.out.println("Round2: " + invokeGreet(c2));

        System.out.println("Same Class<?> identity? " + (c1 == c2));
    }

    static void writeGreeterSource(Path javaFile, String versionLabel) throws IOException {
        String body =
                """
                package hotswap;

                public class GeneratedGreeter {

                    public String greet() {
                        return "%s";
                    }
                }
                """
                        .formatted(versionLabel);
        Files.writeString(javaFile, body);
    }

    static void compile(Path javaFile, Path outDir) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("JavaCompiler unavailable; use a JDK (not a trimmed JRE) for this lab.");
        }
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, null)) {
            Iterable<? extends JavaFileObject> units =
                    fileManager.getJavaFileObjectsFromPaths(List.of(javaFile));
            Boolean ok =
                    compiler
                            .getTask(null, fileManager, null, List.of("-d", outDir.toString()), null, units)
                            .call();
            if (!Boolean.TRUE.equals(ok)) {
                throw new IllegalStateException("javac task failed for " + javaFile);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String invokeGreet(Class<?> clazz) throws ReflectiveOperationException {
        Object instance = clazz.getConstructor().newInstance();
        Method greet = clazz.getMethod("greet");
        return String.valueOf(greet.invoke(instance));
    }
}
