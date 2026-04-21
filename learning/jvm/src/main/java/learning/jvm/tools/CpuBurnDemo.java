package learning.jvm.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * TARGET 模块四：模拟 CPU 飙高，用于练习 {@code top} / {@code top -Hp} / {@code jstack} / Arthas {@code thread}。
 *
 * <p>运行：</p>
 * <pre>
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.tools.CpuBurnDemo -Dexec.args=2
 * jps -l
 * top -Hp &lt;pid&gt;
 * printf '%x\n' &lt;tid&gt;
 * jstack &lt;pid&gt; | less   # 搜 nid=0x...
 * </pre>
 */
public final class CpuBurnDemo {

    private CpuBurnDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * @param args 可选：忙等线程数（1–256），默认 1
     */
    public static void main(String[] args) {
        int threads = 1;
        if (args.length > 0) {
            threads = Math.clamp(Integer.parseInt(args[0]), 1, 256);
        }
        System.out.println("CpuBurnDemo: busy threads=" + threads + " (Ctrl+C to stop)");
        List<Thread> started = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Thread t = new Thread(CpuBurnDemo::busySpin, "cpu-burn-" + i);
            t.setDaemon(false);
            t.start();
            started.add(t);
        }
        for (Thread t : started) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static void busySpin() {
        double x = 0d;
        while (true) {
            x += Math.sin(x);
        }
    }
}
