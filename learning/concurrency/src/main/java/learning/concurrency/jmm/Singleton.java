package learning.concurrency.jmm;

public class Singleton {
    private static volatile Singleton instance;

    private Singleton() {};

    public static Singleton getInstance() {
        if(instance == null) {
            synchronized (Singleton.class) {
                if (instance == null) {
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }

    public static void main(String[] args) {
        new Thread(() -> {
            Singleton in1 = Singleton.getInstance();
            System.out.println("线程1 获取实例：" + in1);
        }).start();
        new Thread(() -> {
            Singleton in1 = Singleton.getInstance();
            System.out.println("线程1 获取实例：" + in1);
        }).start();
        new Thread(() -> {
            Singleton in1 = Singleton.getInstance();
            System.out.println("线程1 获取实例：" + in1);
        }).start();
    }
}
