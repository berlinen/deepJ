package learning.advanced.collection;

import java.util.*;

public final class TopKF {
    private TopKF() {
        throw new AssertionError("noo Instances");
    }

    /**
     * 返回前 {@code k} 个最大元素，按<strong>非递增</strong>顺序（与堆弹出顺序一致，便于断言）。
     *
     * @param nums 输入数组（可为 null 表示空）
     * @param k 个数（必须 &gt;= 0）
     * @return 长度最多为 k 的列表
     */
    public static List<Integer> topKLargest(int[] nums, int k) {
        if (k < 0) throw new IllegalArgumentException("");
        if (k == 0 || nums == null || nums.length == 0) {
            return List.of();
        }

        int n = nums.length;
        int size = Math.min(n, k);
        PriorityQueue<Integer> minHeap = new PriorityQueue<>(size);
        for (int value: nums) {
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
        int[] nums = {1, 0, 6, 4, 10, 8, 12, 3, 11, 17, 5};
        int k = 6;
        List<Integer> top6 = topKLargest(nums, 6);

        System.out.println(top6);
    }
}
