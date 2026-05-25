---
description: 后端安全基线：输入、认证、授权与敏感数据
globs: "projects/**/*.java"
alwaysApply: false
source: .cursor/rules/security-backend.mdc
---

# 后端安全

在 `projects/` 中实现接口、鉴权、持久化时检查：

- 所有外部输入必须校验和限长。
- SQL 使用参数化查询；禁止拼接命令行。
- 区分认证与授权；资源级权限校验必须在服务端执行，不能依赖前端隐藏按钮。
- 密码使用专用哈希算法与盐策略。
- 日志和异常输出必须脱敏手机号、token、证件号等敏感数据。
- 依赖升级要关注已知 CVE；密钥禁止入库。
