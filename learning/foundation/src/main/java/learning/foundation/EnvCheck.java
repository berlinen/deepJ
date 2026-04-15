package learning.foundation;

/**
 * JVM 初探与环境验证
 * 目标：验证 JDK 21 环境并理解基础运行流程
 */
public class EnvCheck {
    public static void main(String[] args) {
        String version = System.getProperty("java.version");
        System.out.println("当前 Java 版本: " + version);

        if (version.startsWith("21")) {
            System.out.println("✅ 环境验证通过：JDK 21 已就绪！");

            // 演示 JDK 21 的新特性：更简洁的 Main 方法 (预览特性) 或 基础语法
            var message = """
                JVM 基础知识回顾：
                1. JDK = JRE + 开发工具
                2. JRE = JVM + 核心类库
                3. .java -> .class -> JVM 运行
                """;
            System.out.println(message);
        } else {
            System.out.println("❌ 环境异常：当前版本不是 21，请检查环境变量。");
        }
    }
}
