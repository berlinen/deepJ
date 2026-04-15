# 阶段九：DevOps 工程化 — 学习目标与计划

> **定位**：DevOps 是大厂工程师的必备技能。不懂容器化、不会 K8s、不懂监控体系，就无法承担线上系统责任。
> **预计周期**：3 周（每日 4 小时）
> **对应项目**：所有项目的容器化部署与监控体系

---

## 总体目标

完成本阶段后，你必须能做到：
- 用 Docker 容器化任意 Spring Boot 应用，多阶段构建镜像
- 用 Docker Compose 编排多服务本地环境（MySQL + Redis + 应用）
- 理解 K8s 核心概念，能用 kubectl 管理 Pod/Service/Deployment
- 搭建 Prometheus + Grafana 监控体系，设置告警规则
- 搭建 ELK 日志体系，实现日志检索与分析
- 通过大厂 DevOps 专项面试（容器/K8s/监控方向）

---

## 模块一：Linux 基础与Shell（第 1-3 天）

### 必须掌握
- **Linux 核心命令**：
  - 文件操作：`ls -la`、`find`、`chmod`、`chown`、`ln -s`
  - 进程管理：`ps aux`、`top`、`kill`、`nohup`、`systemctl`
  - 网络：`netstat -tlnp`、`ss -tulnp`、`curl`、`wget`、`iptables`
  - 日志：`tail -f`、`grep -A -B -C`、`awk`、`sed`
- **Shell 脚本**：变量、条件判断、循环、函数、错误处理（`set -e`）
- **性能诊断命令**：
  - CPU：`top`（P 键排序）、`mpstat`、`vmstat`
  - 内存：`free -h`、`cat /proc/meminfo`
  - 磁盘：`df -h`、`du -sh *`、`iostat`
  - 网络：`iftop`、`nethogs`
- **crontab**：定时任务配置，`* * * * *` 语法

### 实战任务
```bash
#!/bin/bash
# 任务 1：编写应用健康检查脚本
# 检查 Spring Boot 应用是否正常运行
# 若 /actuator/health 返回非 UP，则发送告警邮件并重启应用

APP_URL="http://localhost:8080/actuator/health"
APP_NAME="mall-order"

check_health() {
    status=$(curl -s "$APP_URL" | python3 -c "import sys,json; print(json.load(sys.stdin)['status'])" 2>/dev/null)
    echo "$(date '+%Y-%m-%d %H:%M:%S') - Status: $status"
    if [ "$status" != "UP" ]; then
        echo "ALERT: $APP_NAME is DOWN!" | mail -s "Application Alert" admin@company.com
        systemctl restart "$APP_NAME"
    fi
}

check_health

# 任务 2：自动清理 30 天前的日志文件
find /var/log/app -name "*.log" -mtime +30 -exec rm -f {} \;
echo "Log cleanup completed at $(date)"

# 任务 3：编写 Java 应用部署脚本
# 包含：拉取代码、Maven 构建、停止旧进程、启动新进程、等待健康检查
```

### 面试题
1. `kill -9` 和 `kill -15` 的区别？什么情况下用 -9？
2. 如何查看一个端口被哪个进程占用？
3. Linux 文件权限 755 代表什么含义？
4. `top` 命令中 us、sy、ni、id、wa 分别代表什么？

---

## 模块二：Docker 容器化（第 4-8 天）

### 必须掌握
- **Docker 核心概念**：镜像（Image）、容器（Container）、仓库（Registry）
- **Dockerfile 编写**：
  - `FROM`、`WORKDIR`、`COPY`、`RUN`、`EXPOSE`、`ENTRYPOINT`、`CMD`
  - **多阶段构建**（Multi-stage Build）：第一阶段 Maven 构建，第二阶段仅复制 jar，减小镜像体积
  - `.dockerignore` 排除无关文件
- **Docker 常用命令**：
  - `docker build -t name:tag .`
  - `docker run -d -p 8080:8080 --name app image`
  - `docker logs -f --tail 100 container`
  - `docker exec -it container /bin/bash`
  - `docker ps -a`、`docker stop`、`docker rm`
- **Docker 网络**：bridge（默认）、host、none，容器间通信
- **Docker 数据卷**：`-v /host:/container`，数据持久化
- **Docker Compose**：`docker-compose.yml`，多服务编排，依赖关系（`depends_on`）
- **私有镜像仓库**：Harbor 搭建，`docker login`、`docker push`

### 实战任务
```dockerfile
# 任务 1：mall-order 服务多阶段构建
# 阶段一：Maven 构建（包含 JDK + Maven）
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app
# 先复制 pom.xml，利用缓存层加速重复构建
COPY pom.xml .
RUN mvn dependency:go-offline -q
# 再复制源码构建
COPY src ./src
RUN mvn clean package -DskipTests -q

# 阶段二：运行时（仅 JRE，体积更小）
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# 安全：非 root 用户运行
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser
# 从构建阶段复制 jar
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8003
# 优雅关闭：-Xms256m -Xmx512m
ENTRYPOINT ["java", \
    "-Xms256m", "-Xmx512m", \
    "-XX:+UseG1GC", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
```

```yaml
# 任务 2：Docker Compose 编排完整开发环境
# docker-compose.yml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: mall_order
    volumes:
      - mysql-data:/var/lib/mysql
      - ./sql/init.sql:/docker-entrypoint-initdb.d/init.sql
    ports:
      - "3306:3306"
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    command: redis-server --requirepass redis123
    volumes:
      - redis-data:/data
    ports:
      - "6379:6379"

  nacos:
    image: nacos/nacos-server:v2.3.0
    environment:
      MODE: standalone
      SPRING_DATASOURCE_PLATFORM: mysql
    ports:
      - "8848:8848"
    depends_on:
      mysql:
        condition: service_healthy

  mall-order:
    build: ./mall-order
    ports:
      - "8003:8003"
    environment:
      SPRING_PROFILES_ACTIVE: docker
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/mall_order
    depends_on:
      - mysql
      - redis
      - nacos

volumes:
  mysql-data:
  redis-data:
```

### 面试题
1. Docker 镜像的分层原理是什么？为什么要分层？
2. Docker 容器和虚拟机的区别？
3. `ENTRYPOINT` 和 `CMD` 的区别？
4. 如何减小 Docker 镜像体积？
5. Docker 的 bridge 网络模式下，容器间如何通信？

---

## 模块三：Kubernetes 核心（第 9-14 天）

### 必须掌握
- **K8s 核心概念**：
  - **Pod**：最小调度单元，共享网络和存储
  - **Deployment**：无状态应用部署，副本管理、滚动更新
  - **Service**：服务发现与负载均衡（ClusterIP/NodePort/LoadBalancer）
  - **ConfigMap / Secret**：外部化配置，敏感信息加密存储
  - **Ingress**：HTTP 路由，替代 NodePort 对外暴露服务
  - **PersistentVolume / PVC**：持久化存储
  - **StatefulSet**：有状态应用（MySQL/Redis 集群）
  - **HPA**（Horizontal Pod Autoscaler）：基于 CPU/内存自动扩缩容
- **kubectl 常用命令**：
  - `kubectl get pods -o wide -n namespace`
  - `kubectl describe pod pod-name`
  - `kubectl logs -f pod-name --previous`
  - `kubectl exec -it pod-name -- /bin/sh`
  - `kubectl apply -f deployment.yaml`
  - `kubectl rollout status/undo deployment name`
- **K8s 调度**：节点亲和性（nodeAffinity）、Pod 反亲和性（podAntiAffinity）、污点（Taint）和容忍（Toleration）

### 实战任务
```yaml
# 任务 1：mall-order 服务 K8s 部署配置
# deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: mall-order
  namespace: mall-prod
spec:
  replicas: 3
  selector:
    matchLabels:
      app: mall-order
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1          # 最多多出 1 个 Pod
      maxUnavailable: 0    # 滚动更新时不允许 Pod 不可用
  template:
    metadata:
      labels:
        app: mall-order
    spec:
      containers:
        - name: mall-order
          image: harbor.company.com/mall/order:1.0.0
          ports:
            - containerPort: 8003
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: k8s
            - name: DB_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: mall-secrets
                  key: db-password
          resources:
            requests:
              cpu: 200m
              memory: 512Mi
            limits:
              cpu: 1000m
              memory: 1Gi
          readinessProbe:
            httpGet:
              path: /actuator/health/readiness
              port: 8003
            initialDelaySeconds: 30
            periodSeconds: 10
          livenessProbe:
            httpGet:
              path: /actuator/health/liveness
              port: 8003
            initialDelaySeconds: 60
            periodSeconds: 30
      affinity:
        podAntiAffinity:
          requiredDuringSchedulingIgnoredDuringExecution:
            - topologyKey: kubernetes.io/hostname  # 不同节点各放一个副本

---
# 任务 2：HPA 自动扩缩容
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: mall-order-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: mall-order
  minReplicas: 2
  maxReplicas: 10
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
```

### 面试题
1. K8s 的 Pod、Deployment、Service 分别解决什么问题？
2. K8s 如何实现滚动更新？如何回滚？
3. Deployment 和 StatefulSet 的区别？什么时候用 StatefulSet？
4. K8s 的 Service 有哪几种类型？各自的使用场景？
5. HPA 是什么？基于什么指标扩缩容？

---

## 模块四：Prometheus + Grafana 监控（第 15-18 天）

### 必须掌握
- **监控体系设计**：
  - **四黄金指标**：延迟（Latency）、流量（Traffic）、错误（Error）、饱和度（Saturation）
  - Metrics 类型：Counter、Gauge、Histogram、Summary
- **Prometheus**：
  - PromQL：`rate(http_requests_total[5m])`、`histogram_quantile(0.99, ...)`
  - 配置：`scrape_configs`，自动发现（service_discovery）
  - `Alertmanager`：告警规则、路由（Routes）、静默（Silence）
- **Spring Boot Actuator + Micrometer**：
  - 引入 `micrometer-registry-prometheus` 依赖
  - `/actuator/prometheus` 暴露 Metrics
  - 自定义业务指标：`Counter.builder("order.created").tag("status", status).register(registry)`
- **Grafana**：数据源配置、Dashboard 导入（官方模板 ID）、变量（Variables）

### 实战任务
```java
// 任务 1：为 mall-order 添加业务监控指标
@Service
@RequiredArgsConstructor
public class OrderService {
    private final MeterRegistry meterRegistry;
    private final Counter orderCreatedCounter;
    private final Timer orderProcessTimer;

    @PostConstruct
    public void initMetrics() {
        // 注册指标
        Counter.builder("mall.order.created.total")
            .description("Total orders created")
            .tag("service", "order")
            .register(meterRegistry);

        Timer.builder("mall.order.process.duration")
            .description("Order processing time")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);
    }

    public Order createOrder(OrderRequest req) {
        // 计时
        return orderProcessTimer.recordCallable(() -> {
            Order order = doCreateOrder(req);
            // 计数
            meterRegistry.counter("mall.order.created.total",
                "status", "success").increment();
            return order;
        });
    }
}
```

```yaml
# 任务 2：Prometheus 告警规则
# rules/mall-alerts.yaml
groups:
  - name: mall-order-alerts
    rules:
      # 订单服务错误率超过 5%
      - alert: OrderServiceHighErrorRate
        expr: |
          rate(http_server_requests_seconds_count{job="mall-order",status=~"5.."}[5m])
          /
          rate(http_server_requests_seconds_count{job="mall-order"}[5m]) > 0.05
        for: 2m
        labels:
          severity: critical
        annotations:
          summary: "订单服务错误率过高"
          description: "错误率: {{ $value | humanizePercentage }}"

      # P99 响应时间超过 1 秒
      - alert: OrderServiceHighLatency
        expr: |
          histogram_quantile(0.99, rate(http_server_requests_seconds_bucket{job="mall-order"}[5m])) > 1
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "订单服务 P99 延迟超标"
```

### 面试题
1. 什么是 Prometheus 的四种 Metrics 类型？各自用于什么场景？
2. 如何用 PromQL 计算接口的 P99 延迟？
3. 什么是四黄金指标（Golden Signals）？
4. Prometheus 的 Pull 模型和 Push 模型的区别？

---

## 模块五：ELK 日志体系（第 19-21 天）

### 必须掌握
- **ELK 架构**：Elasticsearch（存储）+ Logstash（采集/处理）+ Kibana（展示）
- **日志采集方案**：
  - 方案 A：Logback → Logstash（TCP Appender）→ Elasticsearch
  - 方案 B（推荐）：Logback 写文件 → Filebeat 采集 → Logstash 处理 → Elasticsearch
- **结构化日志**：JSON 格式日志，包含 traceId、spanId、服务名、日志级别
- **MDC 链路追踪**：`MDC.put("traceId", traceId)`，在 Filter 中注入，全链路透传
- **Kibana**：Index Pattern 配置、KQL 查询语法、Dashboard 创建
- **Elasticsearch**：索引、文档、分片、副本，常用 DSL 查询

### 实战任务
```java
// 任务 1：配置结构化日志 + MDC 链路追踪
// logback-spring.xml 配置 JSON 格式输出
// <dependency: logstash-logback-encoder>

// TraceIdFilter.java - 每次请求注入 traceId
@Component
@Order(1)
public class TraceIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 从请求头获取 traceId（网关透传），没有则生成新的
        String traceId = Optional.ofNullable(request.getHeader("X-Trace-Id"))
            .orElse(UUID.randomUUID().toString().replace("-", ""));
        MDC.put("traceId", traceId);
        response.setHeader("X-Trace-Id", traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();  // 清理，防止内存泄漏（线程池复用）
        }
    }
}
```

```yaml
# 任务 2：Filebeat 配置采集 Spring Boot 日志
# filebeat.yml
filebeat.inputs:
  - type: log
    enabled: true
    paths:
      - /var/log/mall-order/*.log
    fields:
      service: mall-order
      env: prod
    fields_under_root: true
    multiline:
      pattern: '^[0-9]{4}-[0-9]{2}-[0-9]{2}'
      negate: true
      match: after

output.logstash:
  hosts: ["logstash:5044"]
```

### 面试题
1. ELK 的架构是什么？Filebeat 和 Logstash 的区别？
2. 如何在微服务中实现全链路日志追踪？
3. Elasticsearch 的分片（Shard）和副本（Replica）是什么？
4. 为什么要使用结构化日志（JSON 格式）？

---

## 完成标准（自测 Checklist）

- [ ] 能手写 Spring Boot 应用的 Dockerfile（多阶段构建）
- [ ] Docker Compose 编排 MySQL + Redis + 应用可正常运行
- [ ] K8s Deployment + Service + HPA 配置正确，滚动更新可验证
- [ ] Prometheus 采集到 Spring Boot 的业务指标，告警规则配置完成
- [ ] Grafana Dashboard 展示关键指标（QPS、P99、错误率、JVM 内存）
- [ ] ELK 链路追踪：通过 traceId 可查到完整请求链路日志
- [ ] 能不看资料回答本阶段所有面试题

---

## 预期产出文件

```
devops/
├── docker/
│   ├── mall-order/Dockerfile
│   └── docker-compose.yml
├── k8s/
│   ├── namespace.yaml
│   ├── deployment.yaml
│   ├── service.yaml
│   ├── ingress.yaml
│   ├── hpa.yaml
│   └── configmap.yaml
├── monitoring/
│   ├── prometheus/
│   │   ├── prometheus.yml
│   │   └── rules/mall-alerts.yaml
│   └── grafana/
│       └── dashboards/mall-overview.json
└── logging/
    ├── filebeat.yml
    ├── logstash/
    │   └── mall-pipeline.conf
    └── TraceIdFilter.java
```
