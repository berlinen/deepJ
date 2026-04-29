package learning.spring.aop.aspect;

/**
 * 提供当前操作人信息。
 */
@FunctionalInterface
public interface CurrentOperatorProvider {

    /**
     * @return 当前操作人标识
     */
    String currentOperator();
}
