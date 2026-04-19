package learning.concurrency.locks;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 并行加载用户 / 角色 / 权限后合并为权限树（阶段三 · 模块二）。
 *
 * <p>提供 {@link CountDownLatch} 版本与 {@link CompletableFuture} 版本，便于对比代码风格。</p>
 */
public final class ParallelDataLoader {

    private ParallelDataLoader() {
        throw new AssertionError("No instances.");
    }

    /**
     * 权限树（合并结果，练习用字符串占位真实 DTO）。
     *
     * @param userPayload 用户数据
     * @param rolePayload 角色数据
     * @param permissionPayload 权限数据
     */
    public record PermissionTree(String userPayload, String rolePayload, String permissionPayload) {

        /**
         * @return 简单拼接视图（便于断言）
         */
        public String summary() {
            return userPayload + "|" + rolePayload + "|" + permissionPayload;
        }
    }

    /**
     * 使用 {@link CountDownLatch}：三线程并行加载，主线程在栅栏处等待后合并。
     *
     * @param loadUser 加载用户
     * @param loadRoles 加载角色
     * @param loadPermissions 加载权限
     * @return 合并结果
     * @throws InterruptedException 等待被中断
     */
    public static PermissionTree loadWithCountDownLatch(
            Loader loadUser, Loader loadRoles, Loader loadPermissions) throws InterruptedException {
        Objects.requireNonNull(loadUser, "loadUser must not be null");
        Objects.requireNonNull(loadRoles, "loadRoles must not be null");
        Objects.requireNonNull(loadPermissions, "loadPermissions must not be null");

        CountDownLatch done = new CountDownLatch(3);
        AtomicReference<String> user = new AtomicReference<>();
        AtomicReference<String> roles = new AtomicReference<>();
        AtomicReference<String> perms = new AtomicReference<>();

        Thread t1 =
                new Thread(
                        () -> {
                            try {
                                user.set(loadUser.load());
                            } finally {
                                done.countDown();
                            }
                        },
                        "load-user");
        Thread t2 =
                new Thread(
                        () -> {
                            try {
                                roles.set(loadRoles.load());
                            } finally {
                                done.countDown();
                            }
                        },
                        "load-roles");
        Thread t3 =
                new Thread(
                        () -> {
                            try {
                                perms.set(loadPermissions.load());
                            } finally {
                                done.countDown();
                            }
                        },
                        "load-perms");

        t1.start();
        t2.start();
        t3.start();
        done.await();
        return new PermissionTree(user.get(), roles.get(), perms.get());
    }

    /**
     * 使用 {@link CompletableFuture}：三任务并行，全部完成后合并。
     *
     * @param executor 执行器（非空）
     * @param loadUser 加载用户
     * @param loadRoles 加载角色
     * @param loadPermissions 加载权限
     * @return 合并结果
     */
    public static PermissionTree loadWithCompletableFuture(
            Executor executor,
            Loader loadUser,
            Loader loadRoles,
            Loader loadPermissions) {
        Objects.requireNonNull(executor, "executor must not be null");
        Objects.requireNonNull(loadUser, "loadUser must not be null");
        Objects.requireNonNull(loadRoles, "loadRoles must not be null");
        Objects.requireNonNull(loadPermissions, "loadPermissions must not be null");

        CompletableFuture<String> u = CompletableFuture.supplyAsync(loadUser::load, executor);
        CompletableFuture<String> r = CompletableFuture.supplyAsync(loadRoles::load, executor);
        CompletableFuture<String> p = CompletableFuture.supplyAsync(loadPermissions::load, executor);
        return CompletableFuture.allOf(u, r, p)
                .thenApply(ignored -> new PermissionTree(u.join(), r.join(), p.join()))
                .join();
    }

    /**
     * 数据加载函数式接口。
     */
    @FunctionalInterface
    public interface Loader {
        /**
         * @return 载荷字符串
         */
        String load();
    }

    // ===================== 我写的测试 MAIN 方法 =====================
    public static void main(String[] args) throws InterruptedException {
        // 定义三个“加载任务”（模拟从数据库/接口读取）
        Loader loadUser = () -> {
            sleep(1000); // 模拟加载耗时 1 秒
            return "user:张三";
        };

        Loader loadRoles = () -> {
            sleep(1000); // 模拟加载耗时 1 秒
            return "role:管理员";
        };

        Loader loadPermissions = () -> {
            sleep(1000); // 模拟加载耗时 1 秒
            return "perm:读写权限";
        };

        System.out.println("===== 1. 使用 CountDownLatch 并行加载 =====");
        long start1 = System.currentTimeMillis();
        PermissionTree tree1 = ParallelDataLoader.loadWithCountDownLatch(loadUser, loadRoles, loadPermissions);
        System.out.println("结果：" + tree1.summary());
        System.out.println("耗时：" + (System.currentTimeMillis() - start1) + "ms\n");


        System.out.println("===== 2. 使用 CompletableFuture 并行加载 =====");
        ExecutorService executor = Executors.newFixedThreadPool(3);
        long start2 = System.currentTimeMillis();
        PermissionTree tree2 = ParallelDataLoader.loadWithCompletableFuture(executor, loadUser, loadRoles, loadPermissions);
        System.out.println("结果：" + tree2.summary());
        System.out.println("耗时：" + (System.currentTimeMillis() - start2) + "ms");

        executor.shutdown();
    }

    // 模拟耗时
    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
