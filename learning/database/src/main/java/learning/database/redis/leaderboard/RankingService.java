package learning.database.redis.leaderboard;

import java.util.List;
import java.util.Objects;

/**
 * 商品销量排行榜（TARGET 模块三 · 任务 3，ZSet 语义）。
 */
public final class RankingService {

    private final SortedSetCache sortedSetCache;  // 排行榜缓存（ZSet）
    private final String rankingKey;  // 排行榜名字（比如 "product:sale:rank"）

    public RankingService(SortedSetCache sortedSetCache, String rankingKey) {
        this.sortedSetCache = Objects.requireNonNull(sortedSetCache, "sortedSetCache");
        this.rankingKey = Objects.requireNonNull(rankingKey, "rankingKey");
    }

    /** 初始化或覆盖某商品分数。 */
    public void setSales(String productId, double score) {
        sortedSetCache.zadd(rankingKey, score, normalize(productId));
    }

    /** 销量自增（演示 ZINCRBY）。 */
    public void incrementSales(String productId, double delta) {
        sortedSetCache.zincrby(rankingKey, delta, normalize(productId));
    }

    /** Top N（0-based inclusive range）。 */
    public List<SortedSetCache.ScoredMember> topN(int n) {
        if (n <= 0) {
            return List.of();
        }
        return sortedSetCache.zrevrangeWithScores(rankingKey, 0, n - 1L);
    }

    private static String normalize(String productId) {
        return Objects.requireNonNull(productId, "productId");
    }

    public static void main(String[] args) {
        // 1. 创建模拟 Redis 排行榜
        SortedSetCache cache = new InMemorySortedSetCache();

        // 2. 创建排行榜服务
        RankingService service = new RankingService(cache, "product:sale:rank");

        // 3. 设置初始销量
        service.setSales("product1001", 100);
        service.setSales("product1002", 150);
        service.setSales("product1003", 80);

        // 4. 卖出去 5 件 → 销量 +5
        service.incrementSales("product1001", 5);

        // 5. 获取 TOP 2 销量排行榜
        System.out.println("=== 销量 TOP2 ===");
        service.topN(2).forEach(m -> {
            System.out.println("商品：" + m.member() + "，销量：" + m.score());
        });
    }
}
