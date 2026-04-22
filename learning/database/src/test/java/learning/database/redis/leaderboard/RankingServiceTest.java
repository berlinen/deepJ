package learning.database.redis.leaderboard;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankingServiceTest {

    @Test
    void top_n_by_increment() {
        InMemorySortedSetCache z = new InMemorySortedSetCache();
        RankingService ranking = new RankingService(z, "sales");
        ranking.incrementSales("product:1", 100);
        ranking.incrementSales("product:2", 120);
        ranking.incrementSales("product:1", 30);
        List<SortedSetCache.ScoredMember> top = ranking.topN(2);
        assertEquals("product:1", top.get(0).member());
        assertEquals(130.0, top.get(0).score(), 0.0001);
        assertEquals("product:2", top.get(1).member());
        assertEquals(120.0, top.get(1).score(), 0.0001);
    }
}
