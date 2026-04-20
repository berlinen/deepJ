package learning.concurrency.locks;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 生产者消费者三种实现（阶段三 · 模块一）。
 *
 * <p>
 * 方案 A：{@code synchronized} + {@code wait}/{@code notifyAll}
 * </p>
 * <p>
 * 方案 B：{@link ReentrantLock} + {@link Condition}
 * </p>
 * <p>
 * 方案 C：{@link ArrayBlockingQueue}
 * </p>
 */
public final class ProducerConsumer {

    private ProducerConsumer() {
        throw new AssertionError("No instances.");
    }

    /**
     * 有界缓冲区契约。
     */
    public interface BoundedBuffer {
        /**
         * @param value 放入的值
         * @throws InterruptedException 中断
         */
        void put(int value) throws InterruptedException;

        /**
         * @return 取出的值
         * @throws InterruptedException 中断
         */
        int take() throws InterruptedException;
    }

    /** 方案 A：{@code synchronized} + {@code wait}/{@code notifyAll}。 */
    public static final class WaitNotifyBuffer implements BoundedBuffer {
        private final int capacity;
        private final Deque<Integer> deque = new ArrayDeque<>();
        private final Object lock = new Object();

        /**
         * @param capacity 容量（&gt; 0）
         */
        public WaitNotifyBuffer(int capacity) {
            if (capacity < 1)
                throw new IllegalArgumentException("capacity must be >= 1");
            this.capacity = capacity;
        }

        @Override
        public void put(int value) throws InterruptedException {
            synchronized (lock) {
                while (deque.size() == capacity) {
                    lock.wait();
                }
                deque.addLast(value);
                lock.notifyAll();
            }
        }

        @Override
        public int take() throws InterruptedException {
            synchronized (lock) {
                while (deque.isEmpty()) {
                    lock.wait();
                }
                int v = deque.removeFirst();
                lock.notifyAll();
                return v;
            }
        }
    }

    /** 方案 B：{@link ReentrantLock} + {@link Condition}。 */
    public static final class LockConditionBuffer implements BoundedBuffer {
        private final int capacity;
        private final Deque<Integer> deque = new ArrayDeque<>();
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notFull = lock.newCondition();
        private final Condition notEmpty = lock.newCondition();

        /**
         * @param capacity 容量（&gt; 0）
         */
        public LockConditionBuffer(int capacity) {
            if (capacity < 1)
                throw new IllegalArgumentException("capacity must be >= 1");
            this.capacity = capacity;
        }

        @Override
        public void put(int value) throws InterruptedException {
            lock.lockInterruptibly();
            try {
                while (deque.size() == capacity) {
                    notFull.await();
                }
                deque.addLast(value);
                notEmpty.signal();
            } finally {
                lock.unlock();
            }
        }

        @Override
        public int take() throws InterruptedException {
            lock.lockInterruptibly();
            try {
                while (deque.isEmpty()) {
                    notEmpty.await();
                }
                int v = deque.removeFirst();
                notFull.signal();
                return v;
            } finally {
                lock.unlock();
            }
        }
    }

    /** 方案 C：{@link ArrayBlockingQueue}。 */
    public static final class BlockingQueueBuffer implements BoundedBuffer {
        private final BlockingQueue<Integer> queue;

        /**
         * @param capacity 容量（&gt; 0）
         */
        public BlockingQueueBuffer(int capacity) {
            if (capacity < 1)
                throw new IllegalArgumentException("capacity must be >= 1");
            this.queue = new ArrayBlockingQueue<>(capacity);
        }

        @Override
        public void put(int value) throws InterruptedException {
            queue.put(value);
        }

        @Override
        public int take() throws InterruptedException {
            return queue.take();
        }
    }

    /**
     * 将 {@code 0..count-1} 经缓冲区从生产者线程传递到消费者线程，并校验消费总和。
     *
     * @param buffer 缓冲区（非空）
     * @param count  生产数量（&gt; 0）
     * @return 消费到的值之和
     * @throws InterruptedException 中断
     */
    public static int transferSum(BoundedBuffer buffer, int count) throws InterruptedException {
        Objects.requireNonNull(buffer, "buffer must not be null");
        if (count < 1)
            throw new IllegalArgumentException("count must be >= 1");
        int[] sum = new int[1];
        Thread consumer = new Thread(
                () -> {
                    try {
                        for (int i = 0; i < count; i++) {
                            sum[0] += buffer.take();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                },
                "consumer");
        consumer.start();
        for (int i = 0; i < count; i++) {
            buffer.put(i);
        }
        consumer.join();
        return sum[0];
    }

    // ==================== 测试 MAIN 函数 ====================
    public static void main(String[] args) throws InterruptedException {

        // 要传递的数字总数
        int count = 10;

        System.out.println("===== 方案 A：synchronized + wait/notify =====");
        BoundedBuffer bufferA = new WaitNotifyBuffer(5);
        int sumA = transferSum(bufferA, count);
        System.out.println("消费总和：" + sumA);

        System.out.println("\n===== 方案 B：ReentrantLock + Condition =====");
        BoundedBuffer bufferB = new LockConditionBuffer(5);
        int sumB = transferSum(bufferB, count);
        System.out.println("消费总和：" + sumB);

        System.out.println("\n===== 方案 C：ArrayBlockingQueue =====");
        BoundedBuffer bufferC = new BlockingQueueBuffer(5);
        int sumC = transferSum(bufferC, count);
        System.out.println("消费总和：" + sumC);
    }
}
