package learning.concurrency.pool;

import java.util.concurrent.Phaser;

public class PhaserDemo {
  public static void main(String[] args) {
    // 初始 2 个参与者
    Phaser phaser = new Phaser(2);

    System.out.println("初始参与者数量：" + phaser.getRegisteredParties());

    // 线程1
    new Thread(() -> {
      System.out.println("线程1 到达阶段 0");
      phaser.arriveAndAwaitAdvance(); // 等所有人

      System.out.println("线程1 到达阶段 1");
      phaser.arriveAndAwaitAdvance();

      System.out.println("线程1 到达阶段 2，退出");
      phaser.arriveAndDeregister(); // 完成后退出
    }).start();

    // 线程2
    new Thread(() -> {
      System.out.println("线程2 到达阶段 0");
      phaser.arriveAndAwaitAdvance();

      // ========== 动态加一个参与者 ==========
      System.out.println("=== 动态注册线程3 ===");
      phaser.register(); // parties +1

      System.out.println("线程2 到达阶段 1");
      phaser.arriveAndAwaitAdvance();

      System.out.println("线程2 到达阶段 2，退出");
      phaser.arriveAndDeregister();
    }).start();

    // 线程3：动态加入
    new Thread(() -> {
      System.out.println("线程3 到达阶段 1");
      phaser.arriveAndAwaitAdvance();

      System.out.println("线程3 到达阶段 2，退出");
      phaser.arriveAndDeregister();
    }).start();
  }
}