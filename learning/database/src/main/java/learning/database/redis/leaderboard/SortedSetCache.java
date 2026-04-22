package learning.database.redis.leaderboard;

import java.util.List;

/**
 * ZSet 抽象（TARGET 模块三 · 任务 3），便于内存替身与单测。
 */
public interface SortedSetCache {

    void zadd(String key, double score, String member);

    void zincrby(String key, double delta, String member);

    List<ScoredMember> zrevrangeWithScores(String key, long start, long stop);

    /**
     * 带分数的成员。
     *
     * @param member 成员标识
     * @param score 分数
     */
    record ScoredMember(String member, double score) {}
}
