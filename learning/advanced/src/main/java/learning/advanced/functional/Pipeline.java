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
public final class Pipeline<T> {

    private final List<Function<T, T>> stages = new ArrayList<>();

    /**
     * 追加一个处理阶段并返回 this，支持链式调用。
     *
     * @param stage 阶段（非空）
     * @return this
     */
    public Pipeline<T> addStage(Function<T, T> stage) {
        stages.add(Objects.requireNonNull(stage, "stage must not be null"));
        return this;
    }

    /**
     * 顺序执行所有阶段。
     *
     * @param input 输入（可为 null，由各阶段自行处理）
     * @return 最终输出
     */
    public T execute(T input) {
        T current = input;
        for (Function<T, T> stage : stages) {
            current = stage.apply(current);
        }
        return current;
    }

    /**
     * @return 阶段数量
     */
    public int stageCount() {
        return stages.size();
    }

    /**
     * @return 只读的阶段列表视图
     */
    public List<Function<T, T>> stages() {
        return Collections.unmodifiableList(stages);
    }

    /**
     * 字符串工具：移除非字母数字字符（用于管道示例）。
     *
     * @param s 输入（null 返回 null）
     * @return 仅保留字母与数字
     */
    public static String removeNonAlphanumeric(String s) {
        if (s == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        Pipeline<String> pipeline = new Pipeline<>();

        pipeline.addStage(String::trim);
        pipeline.addStage(String::toLowerCase);
        pipeline.addStage(Pipeline::removeNonAlphanumeric);

        // 3. 执行管道！
        String input = "  Hello World! 123+++=  ";
        String out = pipeline.execute(input);

        // 4. 输出结果
        System.out.println("原始字符串：" + input);
        System.out.println("处理后：" + out);
    }
}
