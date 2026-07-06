# MY2000光伏四可数据网关Web管理系统

## 项目简介

光伏四可数据网关Web管理系统是一个面向运维人员的专业数据采集设备管理平台,专为ARM嵌入式平台优化设计。系统通过Web界面实现对通讯通道、设备、遥信、遥测、遥控等核心业务对象的配置管理和实时监控。

## 系统特性

- **轻量化设计**: 针对ARM嵌入式平台优化,内存占用最小(~20MB前端 + ~50MB后端)
- **低资源消耗**: Node.js内存限制128MB,最大并发连接数10个
- **纯静态前端**: 无框架开销,使用原生HTML+JavaScript+CSS
- **实时数据监控**: 支持实时数据刷新和状态监控
- **安全认证**: JWT Token认证,密码bcrypt加密
- **嵌入式部署**: 支持systemd和init.d集成,自动重启机制

## 技术架构

### 前端
- HTML5 + ES6 + CSS3
- Fetch API数据请求
- LocalStorage本地缓存
- 响应式设计(桌面优先)

### 后端
- Express@4 Web服务器
- Node.js@18 ARM版本
- JWT + bcryptjs认证
- JSON文件数据存储
- SSE实时数据推送(可选)

## 目录结构

```
MY2000T/
├── web-ui/              # 前端静态文件
│   ├── login.html       # 登录页面
│   ├── index.html       # 主界面
│   ├── css/             # 样式文件
│   │   ├── login.css
│   │   └── main.css
│   └── js/              # JavaScript文件
│       ├── common.js    # 通用工具
│       ├── auth.js      # 认证模块
│       ├── api.js       # API调用
│       └── main.js      # 主逻辑
├── web-server/          # Express后端服务
│   ├── server.js        # 主服务器文件
│   └── package.json     # 依赖配置
├── config/              # 配置文件目录
│   ├── channel.json     # 通道配置
│   ├── device.json      # 设备配置
│   ├── yx.json          # 遥信配置
│   ├── yc.json          # 遥测配置
│   ├── yk.json          # 遥控配置
│   └── user.json        # 用户认证数据
├── logs/                # 日志目录
│   └── web-server.log   # Web服务器日志
├── scripts/             # 启动脚本
│   ├── start-web.sh     # 启动脚本
│   └── stop-web.sh      # 停止脚本
└── README.md            # 项目文档
```

## 部署说明

### 1. 系统要求
- ARM嵌入式Linux系统
- Node.js@18 ARM版本
- 内存256MB以上
- 存储空间10MB以上

### 2. 安装步骤

#### Windows开发环境测试
```bash
# 安装Node.js依赖
cd web-server
npm install

# 启动服务器(开发模式，使用3000端口)
node server.js

# 访问系统
http://localhost:3000
```

#### ARM嵌入式设备部署
```bash
# 1. 将项目复制到目标设备
scp -r MY2000T/ user@device:/opt/my2000/

# 2. 安装Node.js ARM版本
# 根据设备型号下载对应的Node.js ARM版本

# 3. 安装依赖
cd /opt/my2000/web-server
npm install --production

# 4. 配置数据文件
cd ../config
# 复制现有的channel.json, device.json等配置文件

# 5. 修改端口配置(可选)
# 如需使用80端口(嵌入式设备常用)，修改server.js第12行：
# const PORT = process.env.PORT || 80;
# 注意：80端口需要root权限

# 6. 启动Web服务器
cd ../scripts
chmod +x start-web.sh stop-web.sh
./start-web.sh
```

### 3. systemd集成(推荐)

创建systemd服务文件 `/etc/systemd/system/my2000-web.service`:

```ini
[Unit]
Description=MY2000 Gateway Web Management System
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/my2000
ExecStart=/opt/my2000/scripts/start-web.sh
ExecStop=/opt/my2000/scripts/stop-web.sh
Restart=on-failure
RestartSec=10
StandardOutput=syslog
StandardError=syslog

[Install]
WantedBy=multi-user.target
```

启用服务:
```bash
systemctl enable my2000-web
systemctl start my2000-web
```

### 4. 资源监控

系统内置内存监控机制,每60秒检查一次内存使用情况。如需自定义监控,可创建监控脚本:

```bash
#!/bin/bash
# 资源监控脚本
while true; do
    MEMORY_USAGE=$(ps aux | grep server.js | awk '{print int($6/1024)}')
    if [ $MEMORY_USAGE -gt 100 ]; then
        logger "Web服务器内存超限: ${MEMORY_USAGE}MB"
        systemctl restart my2000-web
    fi
    sleep 60
done
```

## 使用说明

### 1. 登录系统
- 默认用户名: `admin`
- 默认密码: `admin123`
- 登录地址: `http://设备IP地址`

### 2. 功能模块
- **通道管理**: 配置通讯通道(TCP/串口/MQTT等)
- **设备管理**: 配置设备信息和通讯规约
- **遥信管理**: 监控遥信状态和配置参数
- **遥测管理**: 监控遥测数值和越限告警
- **遥控管理**: 配置遥控点和查看操作记录

### 3. 操作指南
- 点击左侧菜单切换不同管理模块
- 点击"添加"按钮创建新配置
- 点击"编辑"按钮修改现有配置
- 点击"删除"按钮删除配置(需确认)
- 实时数据自动刷新,可手动暂停/恢复

## 性能优化建议

1. **内存优化**
   - 控制并发连接数不超过10个
   - 定期清理LocalStorage缓存
   - 避免同时打开多个管理页面

2. **CPU优化**
   - 降低实时数据刷新频率
   - 减少不必要的页面刷新
   - 使用静态文件缓存

3. **网络优化**
   - 限制局域网访问
   - 禁止外网访问
   - 使用HTTP压缩(可选)

## 故障排查

### 问题1: 无法访问Web界面
- 检查服务器是否启动: `ps aux | grep server.js`
- 检查端口是否监听: `netstat -tuln | grep 80`
- 检查防火墙配置: `iptables -L`

### 问题2: 登录失败
- 检查用户名密码是否正确
- 检查user.json文件是否存在
- 检查浏览器Console是否有错误信息

### 问题3: 内存占用过高
- 检查并发连接数: 查看浏览器打开的页面数
- 重启Web服务器: `systemctl restart my2000-web`
- 检查日志文件大小: 使用logrotate轮转日志

## 开发计划

### 当前版本(v1.0)
- 基础的配置管理功能
- 用户认证和权限控制
- 实时数据监控
- ARM平台优化

### 未来版本规划
- SSE实时数据推送
- 配置导入导出功能
- 操作日志记录
- 多用户权限分级
- 移动端优化适配

## 技术支持

如有问题或建议,请联系开发团队。

## 许可证

MIT License

---

© 2026 MY2000光伏四可数据网关团队