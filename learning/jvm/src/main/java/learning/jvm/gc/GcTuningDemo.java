package learning.jvm.gc;

import learning.jvm.memory.WeakRefCache;

import java.util.HashMap;
import java.util.Map;

/**
 * 阶段四 · 模块二：G1 调优压测、静态 Map 泄漏模拟、弱引用缓存与 HashMap 对照。
 *
 * <p>建议 JVM（G1 + GC 日志，与 TARGET 对齐）：</p>
 * <pre>
 * -XX:+UseG1GC -Xms512m -Xmx512m -XX:MaxGCPauseMillis=200
 * -Xlog:gc*:file=gc.log:time,tags
 * </pre>
 *
 * <p>运行（在 {@code learning/jvm} 目录）：</p>
 * <pre>
 * mvn -q -DskipTests package
 * # 分配压力（便于观察 Young GC）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=allocate
 *
 * # 静态 Map 泄漏（建议缩小堆以快速复现，便于 jmap/MAT）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=leak \
 *   "-Dexec.jvmArgs=-Xms64m -Xmx64m -Xlog:gc*:file=target/gc-leak.log:time,tags"
 *
 * # WeakHashMap vs HashMap（弱 key 无强引用时可被回收；本 demo 仅示意，依赖 GC 时机）
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.gc.GcTuningDemo -Dexec.args=compare
 * </pre>
 */
public final class GcTuningDemo {

    private GcTuningDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * @param args {@code allocate} | {@code leak} | {@code compare} | 缺省打印帮助
     */
    public static void main(String[] args) {
        printJvmBanner(); // 打印 JVM 版本、堆大小
        String mode = args.length > 0 ? args[0] : "help";
        switch (mode) {
            case "allocate" -> allocationPressure(); // 制造 GC 压力
            case "leak" -> sessionLeak(); // 模拟内存泄漏
            case "compare" -> compareWeakVsStrongCache(); // 弱引用 vs 强引用
            default -> printUsage(); // 打印用法
        }
    }

    private static void printJvmBanner() {
        Runtime rt = Runtime.getRuntime();
        System.out.println("=== GcTuningDemo ===");
        System.out.println("java.version=" + System.getProperty("java.version"));
        System.out.println("Runtime.maxMemory=" + (rt.maxMemory() / (1024 * 1024)) + " MiB");
        System.out.println();
    }

    private static void printUsage() {
        System.out.println(
                """
                用法: java ... learning.jvm.gc.GcTuningDemo <allocate|leak|compare>
                allocate — 短生命周期大数组分配，制造新生代 GC 压力
                leak     — 静态 Map 不断注册 Session，堆持续增长（配合 jstat/jmap/MAT）
                compare  — WeakRefCache / WeakHashMap vs HashMap 行为对照（弱 key 可被回收）
                """);
    }

    /** 短生命周期分配 + 少量长期引用，便于观察 GC 日志与吞吐。 */
    private static void allocationPressure() {
        long iteration = 0;
        byte[] anchor = new byte[0]; // 保留一个长期引用，避免全部回收
        while (true) {
            byte[] chunk = new byte[256 * 1024]; // 每次分配 256KB 数组
            // 每 1048576 次循环，保留一个数组的强引用（避免被全回收）
            if ((iteration & ((1L << 20) - 1)) == 0) {
                anchor = chunk;
            }
            iteration++;
            if (iteration % 50_000 == 0) {
                System.out.println("iterations=" + iteration + " anchor.len=" + anchor.length);
            }
        }
    }

    /** TARGET：静态 Map 不断积累 Session。 */
    private static void sessionLeak() {
        int i = 0;
        while (true) {
            String id = "session-" + i++;
            // 往静态 Map 里塞 64KB 字节数组
            SessionLeakSimulator.register(id, new byte[64 * 1024]);
            if (i % 500 == 0) {
                System.out.println("registered sessions=" + SessionLeakSimulator.sessionCount());
            }
        }
    }

    /**
     * TARGET：弱引用缓存 vs HashMap。弱侧不保留 key 的强引用；强侧 Map 持有 key，条目不会被回收。
     * 弱引用 vs 强引用对比
     */
    private static void compareWeakVsStrongCache() {
        final int rounds = 50_000;
        WeakRefCache<Object, String> weakCache = new WeakRefCache<>(); // 弱引用缓存
        Map<Object, String> strongMap = new HashMap<>(); // 强引用 Map

        // 弱引用缓存：key 是临时 Object，无外部强引用
        for (int i = 0; i < rounds; i++) {
            Object key = new Object();
            weakCache.put(key, "w" + i);
        }
        // 强引用 Map：key 是临时 Object，但被 Map 强引用
        for (int i = 0; i < rounds; i++) {
            Object key = new Object();
            strongMap.put(key, "s" + i);
        }
        System.gc(); // 手动触发 GC
        try {
            Thread.sleep(200L); // 等 GC 完成
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
         // 打印 GC 后的大小
        System.out.println("After GC (best-effort): WeakRefCache.size=" + weakCache.size());
        System.out.println("After GC (best-effort): HashMap.size=" + strongMap.size());
        System.out.println(
                "说明：WeakRefCache 的 key 无外部强引用时可被回收；HashMap 对 key 为强引用，条目常驻。");
    }
}
