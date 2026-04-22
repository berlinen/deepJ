package learning.database.redis.leaderboard;

import java.util.List;
import java.util.Objects;

/**
 * 商品销量排行榜（TARGET 模块三 · 任务 3，ZSet 语义）。
 */
public final class RankingService {

    private final SortedSetCache sortedSetCache;
    private final String rankingKey;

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
}
