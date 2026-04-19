package learning.concurrency.jmm;

import java.util.concurrent.TimeUnit;

public final class VolatileD {
    private volatile boolean ready;

    public void changeReady() {
        ready = true;
    }

    public boolean isReady() {
        return ready;
    }

    public boolean awaitReady(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.nanoTime() + unit.toNanos(timeout);
        while (!ready) {
            if (System.nanoTime() >= deadline) {
                return false;
            }
            Thread.onSpinWait();
        }
        return true;
    }

    public static void main(String[] args) throws InterruptedException {
        VolatileD demo = new VolatileD();

        new Thread(() -> {
            System.out.println("子线程：开始等待 ready 变成 true...");
            try {
                boolean ok = demo.awaitReady(3, TimeUnit.SECONDS);
                if (ok) {
                    System.out.println("子线程：成功看到 ready = true！");
                } else {
                    System.out.println("子线程：超时了，没看到 ready 变化！");
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        Thread.sleep(1000);
        System.out.println("主线程：把 ready 改成 true");
        demo.changeReady();
    }
}



