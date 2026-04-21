package learning.jvm.memory;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * 阶段四 · 模块一：模拟常见内存相关异常，便于结合 MAT/jmap 与 JVM 参数对照学习。
 *
 * <p>运行方式（在 {@code learning/jvm} 目录）：</p>
 * <pre>
 * mvn -q -DskipTests package
 * # 堆 OOM（建议缩小堆便于快速复现）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.memory.OomDemo -Dexec.args=heap "-Dexec.jvmArgs=-Xms8m -Xmx8m"
 *
 * # 栈溢出（可配合 -Xss256k）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.memory.OomDemo -Dexec.args=stack "-Dexec.jvmArgs=-Xss256k"
 *
 * # Metaspace OOM（建议限制元空间）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.memory.OomDemo -Dexec.args=metaspace "-Dexec.jvmArgs=-XX:MaxMetaspaceSize=32m"
 * </pre>
 *
 * <p>说明：{@code exec:java} 会自动带上依赖（含 ByteBuddy）；若用 {@code java -cp}，需把 ByteBuddy 一并加入 classpath。</p>
 */
public final class OomDemo {

    private OomDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * @param args 第一个参数：{@code heap} | {@code stack} | {@code metaspace}；缺省打印用法
     */
    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "help";
        switch (mode) {
            case "heap" -> heapOutOfMemory();
            case "stack" -> stackOverflow();
            case "metaspace" -> metaspaceOutOfMemory();
            default -> printUsage();
        }
    }

    private static void printUsage() {
        System.out.println(
                """
                用法: java ... learning.jvm.memory.OomDemo <heap|stack|metaspace>
                heap      — 堆 OOM（Java heap space）
                stack     — 栈溢出（StackOverflowError）
                metaspace — 元空间 OOM（Metaspace），依赖 ByteBuddy 动态生成类
                """);
    }

    /** 不断向老年代堆积大数组，触发 {@link OutOfMemoryError}（堆）。 */
    private static void heapOutOfMemory() {
        List<byte[]> holder = new ArrayList<>();
        int chunk = 1024 * 1024;
        for (int i = 0; ; i++) {
            holder.add(new byte[chunk]);
            if (i % 16 == 0) {
                System.out.println("allocated chunks (~MiB): " + (holder.size()));
            }
        }
    }

    /** 无终止递归，触发 {@link StackOverflowError}。 */
    private static void stackOverflow() {
        stackOverflow();
    }

    /**
     * 动态生成并加载大量类，撑爆 Metaspace（需 classpath 上有 ByteBuddy）。
     *
     * <p>强引用 {@link Class}，避免类卸载导致元数据被回收而“迟迟不 OOM”。</p>
     */
    private static void metaspaceOutOfMemory() {
        List<Class<?>> loaded = new ArrayList<>();
        for (int i = 0; ; i++) {
            String name = "learning.jvm.memory.gen.GeneratedType" + i;
            Class<?> type =
                    new ByteBuddy()
                            .subclass(Object.class)
                            .name(name)
                            .make()
                            .load(OomDemo.class.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
                            .getLoaded();
            loaded.add(type);
            if (i % 500 == 0) {
                System.out.println("loaded generated classes: " + loaded.size());
            }
        }
    }
}
