package learning.jvm.gc;

import org.openjdk.jol.info.ClassLayout;

/**
 * 阶段四 · 模块二：验证 JVM 对象年龄计数规则
 * 核心：对象每熬过一次 Minor GC，年龄 +1，默认到 15 岁晋升老年代
 * 依赖：JOL 工具（打印对象内存布局）
 *
 * 这份代码通过 JOL 工具可视化验证对象年龄机制，是 JVM 学习从「理论」到「实战」的关键；
 * 核心逻辑：System.gc() 触发 GC → 对象熬过 GC 年龄 +1 → JOL 打印对象头验证 age；
 * 底层原理：对象头的 age 字段占 4bit，最大 15，这是默认晋升老年代年龄的根源。
 */
public class ObjectAgeDemo {
    public static void main(String[] args) throws InterruptedException {
        // 1. 先触发一次 GC，清空无效对象，让年龄计数机制初始化
        System.gc();
        // 短暂休眠，确保 GC 完成（System.gc() 是建议性 GC，需等执行）
        Thread.sleep(500);

        // 2. 创建新对象，初始年龄为 0
        Object obj = new Object();
        System.out.println("=== 新对象的内存布局（年龄 0）===");
        // 打印对象完整内存布局（重点看 age 字段）
        System.out.println(ClassLayout.parseInstance(obj).toPrintable());

        // 3. 再次触发 GC，对象熬过一次 GC，年龄 +1
        System.gc();
        Thread.sleep(500);
        System.out.println("\n=== 熬过一次 GC 后的内存布局（年龄 1）===");
        System.out.println(ClassLayout.parseInstance(obj).toPrintable());
    }
}