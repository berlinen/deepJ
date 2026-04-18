package learning.advanced.collection;

import java.util.*;

public class WordFrequency2 {
    private WordFrequency2() {
        throw new AssertionError("");
    }

    /**
     * 返回出现次数最高的前 {@code topN} 个单词（按次数降序；次数相同则单词字典序升序）。
     *
     * @param text 文本（null 视为空）
     * @param topN 前 N 个（必须 &gt;= 1）
     * @return 不可变列表，元素为 {@code word -> count}
     */
    public static List<Map.Entry<String, Long>> topNFrequentWords(String text, int topN) {
        if (topN < 1) throw new IllegalArgumentException("topN must be >= 1");
        Map<String, Long> counts = countWords(text == null ? "" : text);
        if(counts.isEmpty()) return List.of();

        Comparator<Map.Entry<String, Long>> worstFirst =
                Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                        .thenComparing(Comparator.comparing(Map.Entry<String, Long>::getKey).reversed());

        PriorityQueue<Map.Entry<String, Long>> heap = new PriorityQueue<>(worstFirst);
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            if(heap.size() < topN) {
                heap.offer(entry);
                continue;
            }
            Map.Entry<String, Long> worst = heap.peek();
            int cmp = Long.compare(entry.getValue(), worst.getValue());
            boolean better = cmp > 0 || (cmp == 0 && entry.getKey().compareTo(worst.getKey()) < 0);
            if (better) {
                heap.poll();
                heap.offer(entry);
            }
        }
        List<Map.Entry<String, Long>> result = new ArrayList<>(heap);
        result.sort(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                .reversed()
                .thenComparing(Map.Entry::getKey));
        List<Map.Entry<String, Long>> out = new ArrayList<>(result.size());
        for(Map.Entry<String, Long> e : result) {
            out.add(new AbstractMap.SimpleImmutableEntry<>(e.getKey(), e.getValue()));
        }
        return  List.copyOf(out);
    }

    private static Map<String, Long> countWords(String text) {
        Map<String, Long> map = new HashMap<>();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                word.append(c);
            } else {
                flushWord(map, word);
            }
        }
        flushWord(map, word);
        return map;
    }

    private static void flushWord(Map<String, Long> map, StringBuilder word) {
        if(word.isEmpty()) return;
        String w = word.toString().toLowerCase(Locale.ROOT);
        word.setLength(0);
        map.merge(w, 1L, Long::sum);
    }
}
