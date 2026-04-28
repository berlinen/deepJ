package learning.spring.aop.proxy;

/**
 * 教学用订单服务接口（JDK 代理要求基于接口）。
 */
public interface OrderService {

    /**
     * @param fail 为 true 时模拟业务失败并抛出运行时异常
     */
    void place(boolean fail);

    /**
     * @return 固定返回值，用于验证代理正确透传返回值
     */
    String status();
}
