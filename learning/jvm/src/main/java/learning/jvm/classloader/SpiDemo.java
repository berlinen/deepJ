package learning.jvm.classloader;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/**
 * TARGET 模块三：JDBC SPI 与双亲委派「破坏」的观察入口。
 *
 * <p>{@link DriverManager} 位于 JDK 核心（Bootstrap/Platform 加载），具体驱动实现由 SPI 在 classpath 上发现；
 * 加载驱动实现类时常依赖 {@linkplain Thread#getContextClassLoader() 线程上下文类加载器（TCCL）}，
 * 否则父加载器找不到应用 classpath 中的 {@code org.h2.Driver}。</p>
 *
 * <p>运行（需本模块依赖 H2）：</p>
 * <pre>
 * mvn -q exec:java -Dexec.mainClass=learning.jvm.classloader.SpiDemo
 * </pre>
 */
public final class SpiDemo {

    private SpiDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * @param args 未使用
     */
    public static void main(String[] args) throws SQLException {
        printLoaderContext();
        try (Connection connection =
                DriverManager.getConnection("jdbc:h2:mem:spi_demo;DB_CLOSE_DELAY=-1")) {
            System.out.println("JDBC connected: " + connection.isValid(1));
            printRegisteredDrivers();
        }
    }

    /** 打印 TCCL、本类与 DriverManager 的加载器，便于对照双亲委派与 SPI。 */
    public static void printLoaderContext() {
        ClassLoader tccl = Thread.currentThread().getContextClassLoader();
        System.out.println("Thread.contextClassLoader = " + tccl);
        System.out.println("SpiDemo.class.classLoader   = " + SpiDemo.class.getClassLoader());
        System.out.println("DriverManager.class.loader  = " + DriverManager.class.getClassLoader());
    }

    /** 枚举当前已注册的 JDBC Driver 及其实现类的 ClassLoader。 */
    public static void printRegisteredDrivers() {
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            Class<? extends Driver> dc = driver.getClass();
            System.out.println("Driver " + dc.getName() + " loaded by " + dc.getClassLoader());
        }
    }
}
