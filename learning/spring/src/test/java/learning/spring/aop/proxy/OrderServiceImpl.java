package learning.spring.aop.proxy;

/**
 * {@link OrderService} 的默认实现。
 */
public final class OrderServiceImpl implements OrderService {

    @Override
    public void place(boolean fail) {
        if (fail) {
            throw new IllegalStateException("inventory insufficient");
        }
    }

    @Override
    public String status() {
        return "OK";
    }
}
