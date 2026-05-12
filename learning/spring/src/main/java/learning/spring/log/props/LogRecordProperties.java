package learning.spring.log.props;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 配置日志记录的属性
 *
 * <p>在 {@code application.properties} 中使用前缀 {@code learning.log}，例如：</p>
 * <pre>{@code learning.log.enabled=true
 * learning.log.print-args=true
 * learning.log.print-result=true}</pre>
 */
@ConfigurationProperties(prefix = "learning.log")
public class LogRecordProperties {
  /** 是否开启日志记录 */
  private boolean enabled = true;

  /** 是否打印方法入参 */
  private boolean printArgs = true;

  /** 是否打印方法返回值 */
  private boolean printResult = true;

  // getter / setter
  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public boolean isPrintArgs() {
    return printArgs;
  }

  public void setPrintArgs(boolean printArgs) {
    this.printArgs = printArgs;
  }

  public boolean isPrintResult() {
    return printResult;
  }

  public void setPrintResult(boolean printResult) {
    this.printResult = printResult;
  }

}
