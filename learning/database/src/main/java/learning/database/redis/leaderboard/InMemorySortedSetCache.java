package learning.database.redis.leaderboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内 ZSet 替身：按 score 排序取 TopN（教学用，非 Redis 协议）。
 */
public final class InMemorySortedSetCache implements SortedSetCache {

    // 外层 key = 排行榜名
    // 内层 member = 用户ID，Double = 分数
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Double>> data = new ConcurrentHashMap<>();

    // 添加一个成员
    @Override
    public void zadd(String key, double score, String member) {
        // 如果排行榜不存在，则创建一个空的ConcurrentHashMap
        // 如果排行榜存在，则将成员和分数添加到ConcurrentHashMap中
        data.computeIfAbsent(key, k -> new ConcurrentHashMap<>()).put(member, score);
    }

    // 增加一个成员的分数
    @Override
    public void zincrby(String key, double delta, String member) {
        // 如果排行榜不存在，则创建一个空的ConcurrentHashMap
        // 如果排行榜存在，则将成员和分数添加到ConcurrentHashMap中
        data.computeIfAbsent(key, k -> new ConcurrentHashMap<>())
                .merge(member, delta, Double::sum);
    }

    // 获取TopN个成员
    @Override
    public List<ScoredMember> zrevrangeWithScores(String key, long start, long stop) {
        // 获取排行榜
        ConcurrentHashMap<String, Double> inner = data.get(key);
        if (inner == null || inner.isEmpty()) {
            return List.of();
        }
        // 将排行榜转换为List<Map.Entry<String, Double>>
        List<Map.Entry<String, Double>> entries = new ArrayList<>(inner.entrySet());
        // 按分数降序排序
        entries.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        // 获取起始位置和结束位置
        int from = (int) Math.max(0, start);
        int to = (int) Math.min(entries.size() - 1, stop);
        if (entries.isEmpty() || from > to) {
            return List.of();
        }
        List<ScoredMember> out = new ArrayList<>();
        // 将排行榜转换为List<ScoredMember> 并返回
        // 从起始位置到结束位置，如果结束位置大于排行榜大小，则返回排行榜大小
        for (int i = from; i <= to && i < entries.size(); i++) {
            Map.Entry<String, Double> e = entries.get(i);
            out.add(new ScoredMember(e.getKey(), e.getValue()));
        }
        return out;
    }

    public static void main(String[] args) {
        SortedSetCache cache = new InMemorySortedSetCache();

        // 1. 添加排行榜数据
        cache.zadd("game:rank", 9000, "user1001");
        cache.zadd("game:rank", 9500, "user1002");
        cache.zadd("game:rank", 8800, "user1003");

        // 2. 给 user1001 加 500 分
        cache.zincrby("game:rank", 500, "user1001");

        // 3. 获取排行榜 TOP 10
        List<ScoredMember> top10 = cache.zrevrangeWithScores("game:rank", 0, 9);

        // 4. 输出
        System.out.println("=== 游戏排行榜 TOP10 ===");
        top10.forEach(sm -> {
            System.out.println("用户：" + sm.member() + "，分数：" + sm.score());
        });
    }
}
