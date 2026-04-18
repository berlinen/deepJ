package learning.advanced.functional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * 简单管道处理器：按顺序执行多个 {@link Function}{@code <T, T>}（阶段二 · 模块二）。
 *
 * <p>典型用法：字符串处理 {@code trim → toLowerCase → removeNonLetters}。</p>
 *
 * @param <T> 数据类型
 */

public final class PipeL<T> {
    private final List<Function<T, T>> stages = new ArrayList<>();

    public PipeL<T> addStage(Function<T, T> stage) {
        stages.add(Objects.requireNonNull(stage, ""));
        return this;
    }

    public int stageCount() {
        return stages.size();
    }

    public List<Function<T, T>> stages() {
        return Collections.unmodifiableList(stages);
    }

    public T excute(T input) {
        T current = input;
        for(Function<T, T> stage : stages) {
            current = stage.apply(current);
        }
        return current;
    }

    public static String removeNonAlphanumeric(String s) {
        if(s == null) return null;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if(Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        Pipeline<String> pipeline = new Pipeline<>();

        pipeline.addStage(String::trim);
        pipeline.addStage(String::toLowerCase);
        pipeline.addStage(PipeL::removeNonAlphanumeric);

        String input = "  Hello World! 123+++=  ";
        String out = pipeline.execute(input);

        // 4. 输出结果
        System.out.println("原始字符串：" + input);
        System.out.println("处理后：" + out);
    }
}
