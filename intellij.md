# IntelliJ IDEA Java 学习指南（快捷键 + 技巧 + 插件）

## 一、核心结论

学会 IntelliJ IDEA 的重点：

1. 快捷键导航
2. Debug 调试
3. 重构能力
4. Maven / Git / Spring 集成


适用于 Java 开发，输入缩写后按 **Tab** 键自动生成代码。

## 一、输出打印相关

| 缩写 | 生成代码效果 | 说明 |
| ---- | ------------ | ---- |
| `sout` | `System.out.println();` | 标准换行打印 |
| `souf` | `System.out.printf();` | 格式化输出 |
| `soutm` | `System.out.println("类名.方法名");` | 打印当前类和方法名 |
| `soutp` | `System.out.println("参数名 = " + 参数);` | 打印方法参数 |
| `soutv` | `System.out.println("变量名 = " + 变量);` | 打印最近变量 |

## 二、main 方法与常用结构

| 缩写 | 生成代码效果 | 说明 |
| ---- | ------------ | ---- |
| `psvm` | `public static void main(String[] args) {}` | main 方法入口 |

## 三、循环相关

| 缩写 | 生成代码效果 | 说明 |
| ---- | ------------ | ---- |
| `fori` | `for (int i = 0; i < ; i++) {}` | 普通 for 循环 |
| `iter` | `for (元素 : 集合/数组) {}` | 增强 for 循环 |
| `itar` | `for (int i = 0; i < 数组.length; i++) {}` | 数组下标遍历 |

## 四、条件判断相关

| 缩写 | 生成代码效果 |
| ---- | ------------ |
| `ifn` | `if (obj == null) {}` |
| `inn` | `if (obj != null) {}` |

## 五、异常与 try-catch

| 缩写 | 生成代码效果 |
| ---- | ------------ |
| `try` | `try {} catch (Exception e) {}` |

## 六、常量、变量、返回

| 缩写 | 生成代码效果 |
| ---- | ------------ |
| `prsf` | `private static final ` |
| `psf` | `public static final ` |
| `return` | `return ;` |

## 七、常用语句块

| 缩写 | 生成代码效果 |
| ---- | ------------ |
| `switch` | `switch () {}` |
| `while` | `while () {}` |
| `do` | `do {} while ();` |
| `synchronized` | `synchronized () {}` |

---

### 使用方式

1. 在 Java 文件中直接输入缩写
2. 按下 **Tab** 自动补全
3. 按 `Ctrl + J` 可查看当前上下文所有可用模板

---

## 二、高频快捷键（Mac）

### 全局搜索

* `Shift Shift`：搜索任何内容（类、文件、设置、Action）
* `⌘ + O`：搜索类
* `⌘ + Shift + O`：搜索文件
* `⌘ + F`：当前文件搜索
* `⌘ + Shift + F`：全局搜索文本

### 跳转导航

* `⌘ + B`：跳到定义
* `⌘ + Option + B`：跳到实现类
* `⌘ + [`：返回上一步
* `⌘ + ]`：前进一步
* `Option + F7`：查看引用位置（Find Usages）

### 编码效率

* `Control + Space`：代码补全
* `Control + Shift + Space`：智能补全
* `⌘ + N`：生成 getter/setter/constructor/toString
* `Option + Enter`：快速修复（万能键）
* `⌘ + /`：单行注释
* `⌘ + Option + L`：格式化代码

### 重构能力

* `Shift + F6`：重命名（安全重构）
* `⌘ + Option + M`：提取方法
* `⌘ + Option + V`：提取变量
* `⌘ + Option + P`：提取参数

### Debug 调试

* `Shift + F9`：启动 Debug
* `F8`：单步执行（Step Over）
* `F7`：进入方法（Step Into）
* `Shift + F8`：跳出方法（Step Out）

---

## 三、Live Template（效率神器）

* `psvm` + Tab：生成 main 方法
* `sout` + Tab：生成打印语句
* `fori` + Tab：for 循环
* `iter` + Tab：遍历集合

---

## 四、Java 开发实战技巧

### 1. 不要手动找文件

使用 `Shift Shift`

### 2. 不要手改变量名

使用 `Shift + F6`

### 3. 不要只靠 println

使用 Debug 断点调试

### 4. 学会看调用链

右键方法 -> Find Usages

### 5. 用 Analyze 检查代码问题

Analyze -> Inspect Code

---

## 五、必装插件（Java 学习推荐）

### 必装

1. Lombok
2. Key Promoter X（提醒快捷键）
3. GitToolBox

### 可选

4. Rainbow Brackets
5. String Manipulation
6. Chinese Language Pack

---

## 六、Maven 配置建议

1. 设置本地 Maven
2. 配置阿里云镜像
3. 设置本地仓库目录
4. 开启自动导入依赖

---

## 七、Git 使用建议

* Commit 小步提交
* 分支开发 feature/*
* 学会 rebase / cherry-pick
* 提交前格式化代码

---

## 八、Java 学习者 30 天熟练计划

### 第1周

* 熟悉搜索 / 跳转 / 补全 / Alt+Enter

### 第2周

* Debug / 重构 / Git

### 第3周

* Maven / Spring Boot Run Config

### 第4周

* 全程键盘操作开发一个小项目

---

## 九、每日训练任务（20分钟）

1. 用快捷键打开类并修改代码
2. 用 Debug 找一个 Bug
3. 用重构快捷键优化代码
4. 用 Git 提交一次代码

---

## 十、目标结果

你要达到：

* 基本不用鼠标
* 能快速定位代码
* 能独立 Debug 问题
* 能高效开发 Java 项目
