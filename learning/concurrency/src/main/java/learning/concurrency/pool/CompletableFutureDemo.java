package learning.concurrency.pool;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * {@link CompletableFuture} 并行查询示例（阶段三 · 模块三）。
 */
public final class CompletableFutureDemo {

    private CompletableFutureDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * 用户详情页聚合：基本信息、角色、最近登录<strong>并行</strong>拉取；每一路超过 {@code timeoutMs} 则使用对应缓存。
     *
     * @param executor 执行器（非空）
     * @param profile 基本信息查询
     * @param roles 角色查询
     * @param lastLogin 最近登录查询
     * @param profileCached 基本信息缓存
     * @param rolesCached 角色缓存
     * @param lastLoginCached 登录缓存
     * @param timeoutMs 单路超时毫秒（&gt; 0）
     * @return 聚合结果
     */
    public static UserPage loadUserPage(
            Executor executor,
            Supplier<String> profile,
            Supplier<String> roles,
            Supplier<String> lastLogin,
            Supplier<String> profileCached,
            Supplier<String> rolesCached,
            Supplier<String> lastLoginCached,
            long timeoutMs) {
        Objects.requireNonNull(executor, "executor must not be null");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be >= 1");
        }
        CompletableFuture<String> pf = CompletableFuture.supplyAsync(profile, executor);
        CompletableFuture<String> rf = CompletableFuture.supplyAsync(roles, executor);
        CompletableFuture<String> lf = CompletableFuture.supplyAsync(lastLogin, executor);

        String p = awaitOrCache(pf, profileCached, timeoutMs);
        String r = awaitOrCache(rf, rolesCached, timeoutMs);
        String l = awaitOrCache(lf, lastLoginCached, timeoutMs);
        return new UserPage(p, r, l);
    }

    /**
     * 简化版：三路并行，无超时（便于单测与演示）。
     *
     * @param executor 执行器
     * @param profile 基本信息
     * @param roles 角色
     * @param lastLogin 最近登录
     * @return 聚合页
     */
    public static UserPage loadUserPageSimple(
            Executor executor,
            Supplier<String> profile,
            Supplier<String> roles,
            Supplier<String> lastLogin) {
        CompletableFuture<String> p = CompletableFuture.supplyAsync(profile, executor);
        CompletableFuture<String> r = CompletableFuture.supplyAsync(roles, executor);
        CompletableFuture<String> l = CompletableFuture.supplyAsync(lastLogin, executor);
        return CompletableFuture.allOf(p, r, l)
                .thenApply(ignored -> new UserPage(p.join(), r.join(), l.join()))
                .join();
    }

    private static String awaitOrCache(
            CompletableFuture<String> future, Supplier<String> cache, long timeoutMs) {
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            return cache.get();
        } catch (ExecutionException e) {
            return cache.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return cache.get();
        }
    }

    /**
     * 用户详情聚合结果。
     *
     * @param profile 基本信息
     * @param roles 角色
     * @param lastLogin 最近登录
     */
    public record UserPage(String profile, String roles, String lastLogin) {}
}
