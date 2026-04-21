package learning.jvm.gc;

import org.openjdk.jol.info.ClassLayout;

public class ObjectAgeDemo {
    public static void main(String[] args) throws InterruptedException {
        // 触发一次GC，让年龄计数生效
        System.gc();

        Object obj = new Object();
        // 打印对象初始布局，年龄是0
        System.out.println(ClassLayout.parseInstance(obj).toPrintable());

        // 再GC一次，对象熬过一次GC，年龄+1
        System.gc();
        System.out.println(ClassLayout.parseInstance(obj).toPrintable());
    }
}