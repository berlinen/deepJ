package learning.advanced.collection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * TopK 问题：找出数组中前 K 个最大元素（阶段二 · 模块一）。
 *
 * <p>使用最小堆维护当前 TopK，时间复杂度 O(n log k)，空间 O(k)。</p>
 */
public final class TopKFinder {

    private TopKFinder() {
        throw new AssertionError("No instances.");
    }

    /**
     * 返回前 {@code k} 个最大元素，按<strong>非递增</strong>顺序（与堆弹出顺序一致，便于断言）。
     *
     * @param nums 输入数组（可为 null 表示空）
     * @param k 个数（必须 &gt;= 0）
     * @return 长度最多为 k 的列表
     */
    public static List<Integer> topKLargest(int[] nums, int k) {
        if (k < 0) throw new IllegalArgumentException("k must be >= 0");
        if (k == 0 || nums == null || nums.length == 0) {
            return List.of();
        }
        int n = nums.length;
        int size = Math.min(k, n);

        PriorityQueue<Integer> minHeap = new PriorityQueue<>(size);
        for (int value : nums) {
            if (minHeap.size() < size) {
                minHeap.offer(value);
            } else if (value > minHeap.peek()) {
                minHeap.poll();
                minHeap.offer(value);
            }
        }

        List<Integer> result = new ArrayList<>(minHeap);
        result.sort(Collections.reverseOrder());
        return Collections.unmodifiableList(result);
    }

    public static void main(String[] args) {
        int[] nums = {4,2,1,9,0,10,12};
        int k = 4;

        List<Integer> top4 = topKLargest(nums, 4);
        System.out.println(top4);
    }
}
