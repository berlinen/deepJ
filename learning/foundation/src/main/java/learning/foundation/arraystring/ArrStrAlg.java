package learning.foundation.arraystring;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ArrStrAlg {
    private ArrStrAlg() {
        throw new  AssertionError("no instances");
    }

    /**
     * 反转字符串（不使用 {@link StringBuilder#reverse()}）。
     *
     * @param s 输入字符串（非空）
     * @return 反转后的字符串
     */
    public static String reverse(String str) {
        Objects.requireNonNull(str,"str must not be null");
        char[] chars = str.toCharArray();
        for(int l = 0, r = chars.length - 1; l < r; l++, r--) {
            char tmp = chars[l];
            chars[l] = chars[r];
            chars[r] = tmp;
        }

        return new String(chars);
    }

    /**
     * 判断是否为回文字符串（严格比较，不忽略空格/大小写）。
     *
     * @param s 输入字符串（非空）
     * @return 是否回文
     */
    public static boolean isPlaindrome(String s) {
        Objects.requireNonNull(s, "s must not be null");
        int l = 0;
        int r = s.length() - 1;
        while (l < r) {
            if(s.charAt(l) != s.charAt(r)) return false;
            l++;
            r--;
        }
        return true;
    }

    /**
     * 找到字符串中第一个不重复的字符。
     *
     * @param s 输入字符串（非空）
     * @return 第一个不重复字符；若不存在返回 {@link Optional#empty()}
     */
    public static Optional<Character> firstNopRepeating(String s) {
        Objects.requireNonNull(s, "s must not be null");

        Map<Character, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            counts.put(c, counts.getOrDefault(c, 0) + 1);
        }

        for(Map.Entry<Character, Integer> e: counts.entrySet()) {
            if(e.getValue() == 1 ) {
                return Optional.of(e.getKey());
            };
        }

        return Optional.empty();
    }

    /**
     * 二维数组顺时针旋转 90 度（返回新矩阵，不原地修改）。
     *
     * <p>约定：输入必须是非空的正方形矩阵（n x n）。</p>
     *
     * @param matrix 输入矩阵（非空）
     * @return 旋转后的新矩阵
     */

    public static int[][] rotateClocKwise90(int[][] matrix) {
        Objects.requireNonNull(matrix, "matrix must not be null");
        if(matrix.length == 0) throw new IllegalArgumentException("matrix must not be empty");
        int n = matrix.length;
        for (int i = 0; i < n; i++) {
            if (matrix[i] == null) throw new NullPointerException("matrix row must not be null");
            if (matrix[i].length != n) throw new IllegalArgumentException("matrix must be square (n x n)");
        }
        int[][] rotated = new int[n][n];
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                rotated[col][n - 1 - row] = matrix[row][col];
            }
        }
        return rotated;
    }

    public static void main(String[] args) {
        System.out.println(reverse("hello"));
        System.out.println(isPlaindrome("heeoeeh"));
        System.out.println(isPlaindrome("hello"));
        System.out.println(firstNopRepeating("hello"));
    }
}
