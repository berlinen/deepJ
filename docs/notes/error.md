# Java 异常全集（error.md）

> 目标：系统理解 Java 常见异常体系、出现原因、典型场景与处理方式。
> 说明：Java 不可能列出“所有”异常（JDK 持续演进且第三方框架也会扩展），本文覆盖 **核心 JDK 高频异常 + 面试常考异常 + 实战常见异常**。

---

# 一、Java 异常体系总览

```text
Throwable
├── Error                 （严重错误，通常程序不处理）
│   ├── OutOfMemoryError
│   ├── StackOverflowError
│   ├── NoClassDefFoundError
│   └── ...
└── Exception             （程序可处理异常）
    ├── Checked Exception     编译期异常
    │   ├── IOException
    │   ├── SQLException
    │   └── ...
    └── RuntimeException      运行时异常
        ├── NullPointerException
        ├── IllegalArgumentException
        ├── IndexOutOfBoundsException
        └── ...
```

---

# 二、最常见 RuntimeException（重点掌握）

## 1. NullPointerException

空指针异常。

场景：

* 对 null 调方法
* 对 null 取属性
* 自动拆箱 null

```java
String s = null;
s.length();
```

避免：Objects.requireNonNull、判空、Optional。

---

## 2. IllegalArgumentException

参数非法。

场景：方法参数值不符合要求。

```java
if (age < 0) throw new IllegalArgumentException("age < 0");
```

适合：校验入参。

---

## 3. IllegalStateException

对象状态不合法。

场景：对象当前状态不允许执行操作。

```java
iterator.remove(); // 未 next 前 remove
```

区别：

* IllegalArgumentException = 参数错
* IllegalStateException = 状态错

---

## 4. IndexOutOfBoundsException

索引越界总类。

子类：

* ArrayIndexOutOfBoundsException
* StringIndexOutOfBoundsException

```java
list.get(10);
```

---

## 5. NumberFormatException

字符串转数字失败。

```java
Integer.parseInt("abc");
```

---

## 6. ClassCastException

类型强转失败。

```java
Object x = "abc";
Integer n = (Integer) x;
```

---

## 7. UnsupportedOperationException

操作不支持。

```java
List.of(1,2).add(3);
```

---

## 8. ArithmeticException

算术异常。

```java
int x = 1 / 0;
```

---

## 9. ConcurrentModificationException

并发修改异常。

```java
for (String s : list) {
  list.remove(s);
}
```

---

## 10. NoSuchElementException

元素不存在。

```java
new Scanner("" ).next();
```

---

# 三、集合相关异常（高频）

## IllegalArgumentException

容量非法、参数非法。

## IndexOutOfBoundsException

List 下标越界。

## ConcurrentModificationException

遍历时修改集合。

## UnsupportedOperationException

不可变集合修改。

## NoSuchElementException

Iterator 没有下一个元素还 next()。

---

# 四、字符串 / 数字相关异常

## NumberFormatException

数字解析失败。

## StringIndexOutOfBoundsException

字符串下标越界。

## IllegalFormatException

String.format 参数格式不匹配。

---

# 五、IO 高频 Checked Exception

## IOException

IO 总类异常。

子类：

* FileNotFoundException
* EOFException
* SocketException
* UTFDataFormatException

```java
Files.readString(Path.of("x.txt"));
```

---

## FileNotFoundException

文件不存在或无权限。

---

## EOFException

读到文件结尾。

---

# 六、数据库异常

## SQLException

数据库访问异常总类。

场景：

* SQL 语法错
* 连接失败
* 唯一键冲突（驱动映射）

实际项目多被 Spring 转换为 DataAccessException。

---

# 七、反射相关异常

## ClassNotFoundException（Checked）

找不到类。

```java
Class.forName("com.demo.User");
```

## NoSuchMethodException

方法不存在。

## NoSuchFieldException

字段不存在。

## InvocationTargetException

反射调用目标方法抛错，被包装。

## IllegalAccessException

无权限访问成员。

---

# 八、线程并发异常

## InterruptedException（Checked）

线程被中断。

```java
Thread.sleep(1000);
```

## TimeoutException

超时。

## RejectedExecutionException

线程池拒绝任务。

## BrokenBarrierException

CyclicBarrier 被破坏。

---

# 九、日期时间异常

## DateTimeParseException

日期解析失败。

```java
LocalDate.parse("2026-99-99");
```

---

# 十、JVM Error（必须认识）

## OutOfMemoryError

内存溢出。

分类：

* Java heap space
* Metaspace
* Direct buffer memory
* unable to create new native thread

## StackOverflowError

递归过深。

## NoClassDefFoundError

编译时有类，运行时加载不到。

## ExceptionInInitializerError

静态初始化块失败。

---

# 十一、Spring 常见（扩展）

## BeanCreationException

Bean 创建失败。

## NoSuchBeanDefinitionException

Bean 不存在。

## HttpMessageNotReadableException

请求体解析失败。

## MethodArgumentNotValidException

参数校验失败。

---

# 十二、面试必问：Checked vs Runtime

## Checked Exception

编译期必须处理。

例如：

* IOException
* SQLException
* InterruptedException

## RuntimeException

运行期异常，可不显式捕获。

例如：

* NullPointerException
* IllegalArgumentException
* ClassCastException

---

# 十三、自定义异常最佳实践

```java
public class BizException extends RuntimeException {
    public BizException(String message) {
        super(message);
    }
}
```

用于：业务规则错误，如余额不足、库存不足。

---

# 十四、资深工程师处理原则

1. 不吞异常（不要空 catch）
2. 保留原始 cause
3. 业务异常与系统异常分离
4. 统一异常处理（ControllerAdvice）
5. 日志记录上下文信息
6. 可恢复异常重试，不可恢复快速失败

---

# 十五、最常见 Top 20 必背

* NullPointerException
* IllegalArgumentException
* IllegalStateException
* IndexOutOfBoundsException
* NumberFormatException
* ClassCastException
* UnsupportedOperationException
* ArithmeticException
* ConcurrentModificationException
* NoSuchElementException
* IOException
* FileNotFoundException
* SQLException
* InterruptedException
* TimeoutException
* OutOfMemoryError
* StackOverflowError
* NoClassDefFoundError
* DateTimeParseException
* RejectedExecutionException

---

# 十六、学习建议

先掌握：

1. RuntimeException 高频 10 个
2. IO / SQL / 线程异常
3. JVM Error 排查
4. Spring 全局异常处理
5. 自定义业务异常体系
