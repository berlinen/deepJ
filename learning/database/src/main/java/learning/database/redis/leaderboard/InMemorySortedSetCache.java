package learning.database.redis.leaderboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内 ZSet 替身：按 score 排序取 TopN（教学用，非 Redis 协议）。
 */
public final class InMemorySortedSetCache implements SortedSetCache {

    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Double>> data = new ConcurrentHashMap<>();

    @Override
    public void zadd(String key, double score, String member) {
        data.computeIfAbsent(key, k -> new ConcurrentHashMap<>()).put(member, score);
    }

    @Override
    public void zincrby(String key, double delta, String member) {
        data.computeIfAbsent(key, k -> new ConcurrentHashMap<>())
                .merge(member, delta, Double::sum);
    }

    @Override
    public List<ScoredMember> zrevrangeWithScores(String key, long start, long stop) {
        ConcurrentHashMap<String, Double> inner = data.get(key);
        if (inner == null || inner.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<String, Double>> entries = new ArrayList<>(inner.entrySet());
        entries.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        int from = (int) Math.max(0, start);
        int to = (int) Math.min(entries.size() - 1, stop);
        if (entries.isEmpty() || from > to) {
            return List.of();
        }
        List<ScoredMember> out = new ArrayList<>();
        for (int i = from; i <= to && i < entries.size(); i++) {
            Map.Entry<String, Double> e = entries.get(i);
            out.add(new ScoredMember(e.getKey(), e.getValue()));
        }
        return out;
    }
}
