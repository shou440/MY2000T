# 光伏四可数据网关Web管理系统 - 技术架构文档

## 1. 架构设计

```mermaid
graph TB
    subgraph "前端层"
        "React应用"
        "用户界面"
        "状态管理"
    end

    subgraph "后端服务层"
        "Express服务器"
        "REST API"
        "认证中间件"
    end

    subgraph "数据访问层"
        "Java后端集成"
        "JSON文件读写"
        "实时数据订阅"
    end

    subgraph "数据存储层"
        "channel.json"
        "device.json"
        "yx.json"
        "yc.json"
        "yk.json"
        "transyx.json"
        "transyc.json"
    end

    "React应用" --> "Express服务器"
    "用户界面" --> "REST API"
    "状态管理" --> "认证中间件"
    "Express服务器" --> "Java后端集成"
    "REST API" --> "JSON文件读写"
    "认证中间件" --> "实时数据订阅"
    "Java后端集成" --> "数据存储层"
    "JSON文件读写" --> "数据存储层"
    "实时数据订阅" --> "数据存储层"
```

## 2. 技术栈说明

### 2.1 ARM嵌入式平台考虑
- **硬件特性**: ARM处理器,内存256MB-512MB,CPU性能受限
- **优化原则**: 轻量级技术栈,最小化内存占用,降低CPU负载
- **部署环境**: Linux嵌入式系统(可能基于BusyBox或精简Linux)

### 2.2 前端技术栈(轻量化方案)
- **方案一(推荐)**: 纯静态HTML + 原生JavaScript + CSS
  - 优点: 无框架开销,内存占用最小(~20MB),加载速度快
  - 技术: HTML5 + ES6 + CSS3 + Fetch API
  - 图表: Chart.js@4轻量版或自绘Canvas
  - 状态管理: 简单JS对象,LocalStorage缓存
- **方案二(可选)**: React@18精简版(如需复杂交互)
  - 生产构建后体积~500KB,运行内存~50-80MB
  - 需谨慎评估内存预算

### 2.3 后端技术栈(优化方案)
- **Web服务器**: Express@4 (轻量级Node.js框架)
- **运行时**: Node.js@18 ARM版本
  - 内存限制: 设置`--max-old-space-size=128`
  - 进程管理: PM2精简配置(单进程,无cluster模式)
- **认证**: 简化JWT + bcryptjs
- **文件操作**: Node.js fs模块(同步读取优化)
- **实时通信**: Server-Sent Events(SSE)替代WebSocket
  - SSE更轻量,单向推送足够,无需WebSocket复杂性
- **日志**: 简化console输出 + 文件轮转(logrotate)
- **内存优化策略**:
  - 避免大对象缓存,及时释放内存
  - 流式处理大文件(逐行读取JSON)
  - 限制并发连接数(最大10个)

### 2.4 部署方案(嵌入式适配)
- **前端**: 静态文件部署在Express或独立轻量Web服务器(如nginx)
- **后端**: Express服务器作为中间层,集成Java网关程序
- **数据**: 继续使用JSON文件存储(保持现有架构,无数据库依赖)
- **端口**: Web管理界面使用3000端口,Java网关程序保持原有端口
- **启动方式**: 集成到my2000.sh脚本,随系统启动
- **资源监控**: 定期检查内存/CPU使用率,超限自动重启服务

## 3. 路由定义

| 路径 | 用途 | 权限要求 |
|------|------|----------|
| `/login` | 用户登录页面 | 无需认证 |
| `/` | 主界面框架(包含左侧菜单) | 需要登录 |
| `/channels` | 通道管理页面 | 需要登录 |
| `/devices` | 设备管理页面 | 需要登录 |
| `/yx` | 遥信管理页面 | 需要登录 |
| `/yc` | 遠测管理页面 | 需要登录 |
| `/yk` | 遥控管理页面 | 需要登录 |
| `/api/login` | 登录API接口 | POST请求 |
| `/api/logout` | 退出登录API | POST请求 |
| `/api/channels` | 通道数据API | GET/POST/PUT/DELETE |
| `/api/devices` | 设备数据API | GET/POST/PUT/DELETE |
| `/api/yx` | 遥信数据API | GET/POST/PUT/DELETE |
| `/api/yc` | 遥测数据API | GET/POST/PUT/DELETE |
| `/api/yk` | 遥控数据API | GET/POST/PUT/DELETE |

## 4. API定义

### 4.1 认证相关API

#### 登录API
```typescript
POST /api/login
Request: {
  username: string;
  password: string;
}
Response: {
  success: boolean;
  token?: string;
  user?: {
    id: string;
    username: string;
    role: 'admin' | 'operator';
  };
  message?: string;
}
```

#### 退出登录API
```typescript
POST /api/logout
Headers: {
  Authorization: string; // JWT token
}
Response: {
  success: boolean;
  message: string;
}
```

### 4.2 通道管理API

#### 获取通道列表
```typescript
GET /api/channels
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  data?: Channel[];
}

interface Channel {
  channel_type: string;
  channel_no: number;
  channel_name: string;
  source_ip: string;
  source_port: number;
  dest_ip: string;
  dest_port: number;
  com_port: string;
  port_baud: number;
  com_parity: number;
  start_bits: number;
  stop_bits: number;
  com_param: string;
  time_out: number;
  check_gap: number;
  is_valid: boolean;
}
```

#### 创建/更新通道
```typescript
POST /api/channels (创建)
PUT /api/channels/:id (更新)
Headers: {
  Authorization: string;
}
Request: Channel对象
Response: {
  success: boolean;
  message?: string;
  data?: Channel;
}
```

#### 删除通道
```typescript
DELETE /api/channels/:id
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  message?: string;
}
```

### 4.3 设备管理API

#### 获取设备列表
```typescript
GET /api/devices
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  data?: Device[];
}

interface Device {
  channel_no: number;
  device_type: number;
  device_no: number;
  device_addr: number;
  protocal: string;
  gather_no: number;
  device_name: string;
  source_ip: string;
  source_port: number;
  dest_ip: string;
  dest_port: number;
  com_port: string;
  port_baud: number;
  com_parity: number;
  start_bits: number;
  stop_bits: number;
  com_param: string;
  time_out: number;
  check_gap: number;
  lua_file: string;
  is_valid: boolean;
}
```

### 4.4 遥信管理API

#### 获取遥信列表
```typescript
GET /api/yx
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  data?: YX[];
}

interface YX {
  yx_index: number;
  device_no: number;
  yx_no: number;
  yx_name: string;
  value0_dec: string;
  value1_dec: string;
  value_map: string;
  is_valid: number;
  is_reserve: boolean;
  soe_flag: boolean;
  value: number;
  fresh_tick: number;
  fresh_time_str: string;
}
```

### 4.5 遥测管理API

#### 获取遥测列表
```typescript
GET /api/yc
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  data?: YC[];
}

interface YC {
  yc_index: number;
  device_no: number;
  yc_no: number;
  yc_name: string;
  scale: number;
  yc_value: number;
  yc_weight: string;
  value_type: string;
  is_valid: boolean;
  threshod: number;
  up_limit: number;
  low_limit: number;
  uplimit_yx_no: number;
  lowlimit_yx_no: number;
  param_no: number;
  fresh_tick: number;
}
```

### 4.6 遥控管理API

#### 获取遥控列表
```typescript
GET /api/yk
Headers: {
  Authorization: string;
}
Response: {
  success: boolean;
  data?: YK[];
}

interface YK {
  yk_index: number;
  yk_type: number;
  device_no: number;
  yk_no: number;
  yx_no: number;
  yx_value: number;
  need_sel: boolean;
  sel_timeout: number;
  commit_timeout: number;
  yk_name: string;
  yk_dec: string;
}
```

## 5. 服务器架构图

```mermaid
graph LR
    "客户端请求" --> "Express路由层"
    "Express路由层" --> "认证中间件"
    "认证中间件" --> "控制器层"
    "控制器层" --> "服务层"
    "服务层" --> "文件访问层"
    "文件访问层" --> "JSON配置文件"
    "服务层" --> "实时数据订阅"
    "实时数据订阅" --> "WebSocket推送"
    "WebSocket推送" --> "客户端实时更新"
```

## 6. 数据模型

### 6.1 数据模型定义

```mermaid
erDiagram
    Channel ||--o{ Device : contains
    Device ||--o{ YX : has
    Device ||--o{ YC : has
    Device ||--o{ YK : has
    Device ||--o{ TransYX : forwards
    Device ||--o{ TransYC : forwards

    Channel {
        int channel_no PK
        string channel_type
        string channel_name
        string source_ip
        int source_port
        string dest_ip
        int dest_port
        string com_port
        int port_baud
        int com_parity
        int start_bits
        int stop_bits
        string com_param
        int time_out
        int check_gap
        boolean is_valid
    }

    Device {
        int device_no PK
        int channel_no FK
        int device_type
        int device_addr
        string protocal
        int gather_no
        string device_name
        string lua_file
        boolean is_valid
    }

    YX {
        int yx_index PK
        int device_no FK
        int yx_no
        string yx_name
        string value0_dec
        string value1_dec
        boolean is_reserve
        boolean soe_flag
        int value
    }

    YC {
        int yc_index PK
        int device_no FK
        int yc_no
        string yc_name
        float scale
        float yc_value
        string yc_weight
        float threshod
        float up_limit
        float low_limit
    }

    YK {
        int yk_index PK
        int device_no FK
        int yk_no
        int yk_type
        int yx_no FK
        string yk_name
        boolean need_sel
        int sel_timeout
        int commit_timeout
    }
```

### 6.2 数据定义语言

由于项目使用JSON文件存储数据,不需要SQL DDL语句。数据文件格式遵循现有的JSON结构:

#### channel.json 结构
```json
[
  {
    "channel_type": "TCPServer",
    "channel_no": 4,
    "channel_name": "IEC104转发通道",
    "source_ip": "127.0.0.1",
    "source_port": 2404,
    "dest_ip": "127.0.0.1",
    "dest_port": 2405,
    "com_port": "ttyS1",
    "port_baud": 9600,
    "com_parity": 0,
    "start_bits": 1,
    "stop_bits": 1,
    "com_param": "",
    "time_out": 6000,
    "check_gap": 10000,
    "is_valid": 1
  }
]
```

#### 用户认证数据 (新增user.json)
```json
[
  {
    "id": "admin",
    "username": "admin",
    "password": "hashed_password_here",
    "role": "admin",
    "created_at": "2026-01-01T00:00:00Z"
  }
]
```

## 7. 安全策略

### 7.1 认证机制
- 使用JWT Token进行身份验证
- Token有效期设置为24小时
- Token包含用户ID、角色信息
- 每次API请求都需要在Header中携带Token

### 7.2 密码安全
- 密码使用bcryptjs进行哈希加密
- 哈希强度设置为10轮
- 不存储明文密码
- 支持密码修改功能

### 7.3 操作权限控制
- 系统管理员: 所有操作的完整权限
- 运维人员: 只能查看和编辑配置,不能删除通道和设备
- 遥控执行操作需要管理员权限
- 所有API请求都需要验证Token有效性

### 7.4 数据安全
- 文件读写操作需要权限验证
- 重要操作(删除、遥控执行)需要二次确认
- 操作日志记录所有关键操作
- 定期备份配置文件

## 8. 实时数据推送机制(ARM优化)

### 8.1 Server-Sent Events(SSE)替代WebSocket
- **方案优势**: SSE比WebSocket更轻量,单向推送满足监控需求
- **实现方式**: Express使用sse库实现单向数据推送
- **连接管理**: 客户端通过EventSource API接收推送
- **错误处理**: 连接断开时自动重连(重连间隔5秒)
- **内存优化**: 避免WebSocket的连接池管理开销

### 8.2 数据推送频率(低资源消耗)
- **遥信数据**: 变化立即推送(避免定时轮询)
- **遥测数据**: 每10秒推送一次(降低频率减少CPU负载)
- **通道状态**: 每30秒推送一次(进一步降低资源消耗)
- **客户端控制**: 支持客户端主动请求推送或暂停推送
- **数据压缩**: 推送数据使用JSON精简格式,减少传输量

### 8.3 内存优化策略
- **流式读取**: 使用fs.createReadStream逐行读取JSON文件
- **数据过滤**: 只推送变化的数据,避免全量推送
- **连接限制**: 最多支持5个并发SSE连接
- **缓冲清理**: 推送后立即清理内存缓冲区

## 9. 部署说明(ARM嵌入式适配)

### 9.1 目录结构
```
/opt/my2000/  # 嵌入式设备标准部署路径
├── bin/
│   ├── my2000.jar           # Java网关程序
│   ├── node                 # Node.js ARM版本二进制
│   └── web-server.js        # Express服务器启动脚本
├── web-ui/                  # 前端静态文件
│   ├── index.html
│   ├── css/
│   ├── js/
│   └── assets/
├── config/                  # 配置文件目录
│   ├── channel.json
│   ├── device.json
│   ├── yx.json
│   ├── yc.json
│   ├── yk.json
│   ├── transyx.json
│   ├── transyc.json
│   ├── user.json           # 用户认证数据
│   └── web-server.json     # Web服务器配置
├── logs/                    # 日志目录
│   ├── gateway.log         # Java网关日志
│   ├── web-server.log      # Web服务器日志
│   └── access.log          # 访问日志
└── scripts/                 # 启动脚本
    ├── my2000.sh            # 主启动脚本(集成Web服务器)
    ├── start-web.sh         # Web服务器启动脚本
    └── stop-web.sh          # Web服务器停止脚本
```

### 9.2 启动流程(嵌入式优化)
1. **系统启动**: my2000.sh脚本随系统init启动(通过systemd或init.d)
2. **Java网关启动**: 先启动Java网关程序(保持原有启动方式)
3. **Web服务器启动**: 等待Java网关启动后启动Express服务器
   - 启动命令: `node --max-old-space-size=128 bin/web-server.js`
   - 内存限制: 128MB,防止内存溢出
4. **服务监控**: 启动看门狗进程监控Web服务状态
5. **异常恢复**: 服务异常时自动重启(最多重启3次)

### 9.3 端口配置
- **Java网关程序**: 原有端口配置不变(2404等)
- **Express Web服务器**: 80端口(嵌入式设备常用端口)
- **SSE推送**: 使用同一80端口(无需额外端口)

### 9.4 性能监控与优化
#### 9.4.1 资源监控脚本
```bash
#!/bin/bash
# 监控Web服务器资源使用
MEMORY_LIMIT=100  # MB
CPU_LIMIT=80      # %

while true; do
    MEMORY_USAGE=$(ps aux | grep web-server.js | awk '{print int($6/1024)}')
    CPU_USAGE=$(ps aux | grep web-server.js | awk '{print int($3)}')

    if [ $MEMORY_USAGE -gt $MEMORY_LIMIT ] || [ $CPU_USAGE -gt $CPU_LIMIT ]; then
        logger "Web服务器资源超限: 内存${MEMORY_USAGE}MB CPU${CPU_USAGE}%"
        systemctl restart my2000-web
    fi

    sleep 60  # 每60秒检查一次
done
```

#### 9.4.2 内存优化配置
- **Node.js启动参数**: `--max-old-space-size=128 --max-semi-space-size=16`
- **文件缓存**: 关闭静态文件缓存,减少内存占用
- **日志轮转**: 使用logrotate每日轮转日志,防止日志文件过大
- **并发限制**: 限制HTTP并发连接数(最多10个)

### 9.5 嵌入式Linux系统集成
#### 9.5.1 systemd服务配置(推荐)
```ini
[Unit]
Description=MY2000 Gateway Web Management System
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/my2000
ExecStart=/opt/my2000/scripts/my2000.sh
Restart=on-failure
RestartSec=10
StandardOutput=syslog
StandardError=syslog

[Install]
WantedBy=multi-user.target
```

#### 9.5.2 init.d启动脚本(兼容方案)
```bash
#!/bin/sh
# /etc/init.d/my2000

case "$1" in
    start)
        echo "Starting MY2000 Gateway..."
        /opt/my2000/scripts/my2000.sh &
        ;;
    stop)
        echo "Stopping MY2000 Gateway..."
        killall java
        killall node
        ;;
    restart)
        $0 stop
        sleep 2
        $0 start
        ;;
    *)
        echo "Usage: $0 {start|stop|restart}"
        exit 1
        ;;
esac

exit 0
```

### 9.6 网络访问配置
- **本地访问**: 通过设备IP地址访问Web界面(http://设备IP)
- **防火墙**: 配置iptables开放80端口
- **HTTPS**: 可选配置(如需安全性,使用轻量级自签名证书)
- **访问控制**: 限制局域网访问,禁止外网访问

### 9.7 备份与恢复
- **配置备份**: 每日自动备份config目录到/var/backups/my2000
- **恢复流程**: 从备份目录恢复JSON配置文件
- **备份脚本**: 使用cron定时任务每日凌晨备份