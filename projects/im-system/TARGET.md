# 项目四：分布式即时通讯系统 (im-system) — 学习目标与计划

> **定位**：网络编程与长连接架构实战。突破传统 HTTP 请求响应模式，掌握 TCP、Netty、WebSocket 及分布式在线状态管理。
> **预计周期**：14 天（每日 4 小时）
> **前置要求**：掌握 Java IO/NIO 模型、多线程基础、Redis 基本数据结构。

---

## 项目背景

传统的电商或管理系统主要基于短连接 (HTTP)，而微信、钉钉等 IM 软件以及系统内部的消息推送（如客服聊天、实时扫码登录反馈）都需要长连接架构。本项目将手写一个基于 Netty 的高性能 IM 服务端，支持 WebSocket 协议，实现单聊、群聊、离线消息持久化及多节点集群方案。

## 总体目标

完成本项目后，你必须能做到：
- 区分 BIO、NIO、AIO 概念，理解 epoll 的原理
- 熟练使用 Netty 核心组件开发 WebSocket 长连接服务端
- 设计并实现 IM 核心协议包格式（心跳、认证、单聊、群聊）
- 使用 Redis 实现分布式环境下的用户在线状态管理及 Session 路由
- 掌握消息序列化与反序列化（Protobuf / JSON）

---

## 模块一：NIO 与 Netty 基础（第 1-4 天）

### 必须掌握
- **IO 模型**：阻塞与非阻塞，同步与异步的区别。Selector 多路复用机制。
- **Netty 核心架构**：`EventLoopGroup` (Boss/Worker)、`ChannelPipeline`、`ChannelHandlerContext`。
- **粘包与半包**：什么是 TCP 粘包拆包，如何通过 `LengthFieldBasedFrameDecoder` 等解码器解决。
- **WebSocket 协议**：握手过程、数据帧 (Frame) 格式，与纯 TCP Socket 的区别。

### 实战任务
```java
// 任务 1：搭建基于 Netty 的 WebSocket 服务端启动器
@Component
public class NettyServer {
    @Value("${netty.port:8080}")
    private int port;
    
    private EventLoopGroup bossGroup = new NioEventLoopGroup(1);
    private EventLoopGroup workerGroup = new NioEventLoopGroup(); // 默认 CPU 核心数 * 2

    @PostConstruct
    public void start() throws InterruptedException {
        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
            .channel(NioServerSocketChannel.class)
            .option(ChannelOption.SO_BACKLOG, 128)
            .childOption(ChannelOption.SO_KEEPALIVE, true)
            .childHandler(new ChannelInitializer<SocketChannel>() {
                @Override
                protected void initChannel(SocketChannel ch) {
                    ChannelPipeline pipeline = ch.pipeline();
                    // HTTP 编解码器（WebSocket 握手需要）
                    pipeline.addLast(new HttpServerCodec());
                    // 大块数据支持
                    pipeline.addLast(new ChunkedWriteHandler());
                    // 聚合 HTTP 报文
                    pipeline.addLast(new HttpObjectAggregator(65536));
                    // WebSocket 协议处理器，处理握手和心跳 ping/pong，指定路由 /ws
                    pipeline.addLast(new WebSocketServerProtocolHandler("/ws"));
                    // 自定义业务处理器
                    pipeline.addLast(new ImMessageHandler());
                }
            });
            
        // 绑定端口，异步启动
        bootstrap.bind(port).sync();
        System.out.println("Netty WebSocket server started on port: " + port);
    }
}
```

---

## 模块二：通信协议与消息处理（第 5-8 天）

### 必须掌握
- **自定义消息载体**：定义统一的消息 JSON 格式（包含命令类型、发送方、接收方、内容）。
- **Channel 组管理**：使用 `ChannelGroup` 维护本地连接，使用 `ConcurrentHashMap` 映射 userId 和 Channel。
- **心跳保活**：基于 `IdleStateHandler` 检测读写空闲，超时自动断开死连接。

### 实战任务
```java
// 任务：实现核心业务处理器，处理认证、私聊与心跳
@ChannelHandler.Sharable
public class ImMessageHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    // 映射 用户ID -> Channel
    public static final ConcurrentHashMap<String, Channel> USER_CHANNEL_MAP = new ConcurrentHashMap<>();

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        String payload = frame.text();
        ImMessage msg = JSON.parseObject(payload, ImMessage.class);
        
        switch (msg.getType()) {
            case AUTH:
                // 1. 认证鉴权（校验 token），绑定 Channel 和 UserId
                String userId = validateToken(msg.getToken());
                if (userId != null) {
                    USER_CHANNEL_MAP.put(userId, ctx.channel());
                    // 标记连接属性
                    ctx.channel().attr(AttributeKey.<String>valueOf("userId")).set(userId);
                } else {
                    ctx.channel().close();
                }
                break;
                
            case CHAT:
                // 2. 处理单聊消息
                Channel targetChannel = USER_CHANNEL_MAP.get(msg.getToUserId());
                if (targetChannel != null && targetChannel.isActive()) {
                    // 用户在本地节点在线，直接推送
                    targetChannel.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(msg)));
                } else {
                    // 用户不在线，或在其他节点（后续分布式章节处理）
                    saveOfflineMessage(msg);
                }
                break;
                
            case HEARTBEAT:
                // 3. 响应心跳
                ctx.writeAndFlush(new TextWebSocketFrame("PONG"));
                break;
        }
    }
    
    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        // 连接断开，移除映射
        String userId = ctx.channel().attr(AttributeKey.<String>valueOf("userId")).get();
        if (userId != null) {
            USER_CHANNEL_MAP.remove(userId);
        }
    }
}
```

---

## 模块三：分布式集群架构（第 9-11 天）

### 必须掌握
- **单机瓶颈**：单台服务器最多支撑几万到几十万长连接，大规模系统必须支持集群部署。
- **路由问题**：UserA 连在 Server1，UserB 连在 Server2，UserA 给 UserB 发消息如何找到对应节点？
- **Redis 路由表**：使用 Redis 记录 `UserId -> Server_IP:Port` 映射信息。
- **节点间通信**：引入 RocketMQ 或 Redis Pub/Sub，用于不同 IM 节点之间的消息中转。

### 实战任务
```java
// 任务：结合 Redis 路由表的跨节点消息发送逻辑
public void sendMessage(ImMessage msg) {
    // 1. 先检查接收方是否在本机
    Channel channel = USER_CHANNEL_MAP.get(msg.getToUserId());
    if (channel != null && channel.isActive()) {
        channel.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(msg)));
        return;
    }
    
    // 2. 不在本机，查询 Redis 路由表看他在哪个节点
    // Redis key 示例： im:route:{userId} -> "192.168.1.100:8080"
    String targetServer = redisTemplate.opsForValue().get("im:route:" + msg.getToUserId());
    
    if (targetServer != null) {
        // 3. 用户在其他节点在线，将消息推送到 MQ，目标节点订阅该 Topic
        // topic: im-message-topic, tag: 目标节点IP标识
        mqProducer.sendMessageToOtherNode(targetServer, msg);
    } else {
        // 4. 用户完全离线，保存离线消息入库
        saveOfflineMessage(msg);
    }
}
```

---

## 模块四：离线消息与已读回执（第 12-14 天）

### 必须掌握
- **离线消息拉取**：用户上线后，主动向服务器发起 Pull 请求，拉取未读的离线消息。
- **消息时序**：保证消息的绝对顺序，通常利用雪花算法生成递增的 Message ID。
- **可靠性投递**：客户端收到消息需回复 ACK。若服务器未收到 ACK，在重新登录或重连时需重新下发。

### 实战任务
```sql
-- 任务：设计离线消息表结构
CREATE TABLE im_offline_message (
    id BIGINT PRIMARY KEY COMMENT '雪花算法ID，保证时序',
    from_user_id VARCHAR(64) NOT NULL,
    to_user_id VARCHAR(64) NOT NULL,
    content TEXT NOT NULL,
    msg_type TINYINT NOT NULL COMMENT '1:文本 2:图片 3:系统通知',
    status TINYINT DEFAULT 0 COMMENT '0:未读 1:已读',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_to_user_status (to_user_id, status)
);
```

---

## 完成标准（自测 Checklist）

- [ ] 成功编写 HTML/JS 客户端页面，能与 Netty 后端建立 WebSocket 建立连接。
- [ ] 开启两个浏览器窗口模拟 A、B 两个用户，成功完成 Auth 认证并互发消息。
- [ ] 能解释并验证 `IdleStateHandler` 的心跳断开机制（停止发心跳 60s 后服务端主动断开）。
- [ ] 启动两个不同的后端实例模拟分布式，实现 UserA(连实例1) 成功给 UserB(连实例2) 发送消息。
- [ ] 关闭 A 的浏览器，B 给 A 发消息落入数据库。A 重新上线后，成功收到刚才的离线消息。

---

## 预期产出文件

```
projects/im-system/
├── src/main/java/com/example/im/
│   ├── ImApplication.java
│   ├── server/
│   │   ├── NettyServer.java            # Netty 启动引导类
│   │   ├── ImChannelInitializer.java   # Pipeline 配置
│   │   └── handler/
│   │       ├── ImMessageHandler.java   # 核心消息分发
│   │       └── HeartbeatHandler.java   # 心跳读写空闲处理
│   ├── protocol/
│   │   ├── ImMessage.java              # 统一消息载体 Bean
│   │   └── MessageTypeEnum.java        # AUTH/CHAT/HEARTBEAT/ACK
│   ├── service/
│   │   ├── SessionManager.java         # 本地Channel与Redis路由管理
│   │   └── OfflineMessageService.java  # 离线消息拉取与存储
│   └── mq/
│       └── NodeMessageListener.java    # 节点间消息中转消费者
└── src/main/resources/
    └── static/
        └── chat.html                   # 原生 WebSocket 前端测试页
```
