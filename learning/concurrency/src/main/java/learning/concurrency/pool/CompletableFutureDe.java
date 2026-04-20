package learning.concurrency.pool;

import java.util.Objects;
import java.util.concurrent.*;
import java.util.function.Supplier;

public class CompletableFutureDe {
    private CompletableFutureDe() {
        throw new AssertionError("");
    }

    public static UserPage loadUserPage(
            Executor executor,
            Supplier<String> profile,
            Supplier<String> roles,
            Supplier<String> lastLogin,
            Supplier<String> profileCached,
            Supplier<String> rolesCached,
            Supplier<String> lastLoginCached,
            long timeoutMs
    ) {
        Objects.requireNonNull(executor, "");
        if(timeoutMs < 1) {
            throw new IllegalArgumentException("");
        }
        CompletableFuture<String> pf = CompletableFuture.supplyAsync(profile, executor);
        CompletableFuture<String> rf = CompletableFuture.supplyAsync(roles, executor);
        CompletableFuture<String> lf = CompletableFuture.supplyAsync(lastLogin, executor);

        String p = awaitOrCache(pf, profileCached, timeoutMs);
        String r = awaitOrCache(rf, rolesCached, timeoutMs);
        String l = awaitOrCache(lf, lastLoginCached, timeoutMs);
        return new UserPage(p, r, l);
    };



    private static String awaitOrCache(CompletableFuture<String> future, Supplier<String> cache, long timeoutMs) {
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return cache.get();
        } catch (ExecutionException e) {
            return cache.get();
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            return  cache.get();
        }
    }

    public record UserPage(String profile, String roles, String lastLogin) {
    }

    public static void main(String[] args) {
        // 创建线程
        Executor executor = Executors.newFixedThreadPool(3);

        System.out.println("=== 开始并行查询用户页面 ===");

        UserPage userPage = CompletableFutureDe.loadUserPage(
                executor,
                () -> {
                    sleep(100);
                    return "用户信息: 张三";
                },
                () -> {
                    sleep(150);
                    return "角色: 管理员";
                },
                () -> {
                    sleep(500);
                    return "最近登录: 2025-01-01";
                }, // 这个慢
                // 缓存兜底
                () -> "缓存: 用户信息",
                () -> "缓存: 角色",
                () -> "缓存: 最近登录",
                300 // 超时 300ms
        );
        System.out.println("最终结果 = " + userPage);
    }

    private static void sleep(long timeoutMs) {
       try {
           Thread.sleep(timeoutMs);
       } catch (InterruptedException e) {
           Thread.currentThread().interrupt();
       }
    }
}
