// 光伏四可数据网关Web管理系统 - Express服务器
// ARM嵌入式优化版本

const express = require('express');
const path = require('path');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const fs = require('fs');
const cors = require('cors');
const http = require('http');
const WebSocket = require('ws');
const RealtimeDataSimulator = require('./realtime-simulator');

const app = express();
const PORT = process.env.PORT || 3000; // 开发环境使用3000端口，ARM设备部署时可改为80

// 内存优化配置
const MAX_CONNECTIONS = 10; // 最大并发连接数
const JWT_SECRET = 'my2000_gateway_secret_key_2026';
const JWT_EXPIRES_IN = '24h';

// 中间件配置
app.use(cors());
app.use(express.json({ limit: '1mb' })); // 限制请求体大小,减少内存占用
app.use(express.static(path.join(__dirname, '../web-ui'))); // 静态文件服务

// 连接数限制中间件
let currentConnections = 0;
app.use((req, res, next) => {
    if (currentConnections >= MAX_CONNECTIONS) {
        return res.status(503).json({ success: false, message: '服务繁忙,请稍后重试' });
    }
    currentConnections++;
    res.on('finish', () => {
        currentConnections--;
    });
    next();
});

// 数据文件路径配置
const DATA_PATH = path.join(__dirname, '../config');

// 用户认证数据加载
function loadUsers() {
    try {
        const userFile = path.join(DATA_PATH, 'user.json');
        if (fs.existsSync(userFile)) {
            const data = fs.readFileSync(userFile, 'utf8');
            return JSON.parse(data);
        }
        // 默认管理员账户
        const defaultUsers = [
            {
                id: 'admin',
                username: 'admin',
                password: bcrypt.hashSync('admin123', 10), // 默认密码admin123
                role: 'admin',
                created_at: new Date().toISOString()
            }
        ];
        fs.writeFileSync(userFile, JSON.stringify(defaultUsers, null, 2));
        return defaultUsers;
    } catch (error) {
        console.error('Load users error:', error);
        return [];
    }
}

// JWT认证中间件
function authMiddleware(req, res, next) {
    const token = req.headers.authorization?.replace('Bearer ', '');
    
    if (!token) {
        return res.status(401).json({ success: false, message: '未提供认证Token' });
    }
    
    try {
        const decoded = jwt.verify(token, JWT_SECRET);
        req.user = decoded;
        next();
    } catch (error) {
        return res.status(401).json({ success: false, message: 'Token无效或已过期' });
    }
}

// 认证API路由
app.post('/api/login', (req, res) => {
    console.log('Login request received:', req.body);
    
    const { username, password } = req.body;
    
    if (!username || !password) {
        console.log('Login failed: missing username or password');
        return res.json({ success: false, message: '请输入用户名和密码' });
    }
    
    const users = loadUsers();
    const user = users.find(u => u.username === username);
    
    if (!user) {
        console.log('Login failed: user not found -', username);
        return res.json({ success: false, message: '用户名不存在' });
    }
    
    if (!bcrypt.compareSync(password, user.password)) {
        console.log('Login failed: wrong password for user -', username);
        return res.json({ success: false, message: '密码错误' });
    }
    
    console.log('Login successful for user:', username);
    
    const token = jwt.sign(
        { id: user.id, username: user.username, role: user.role },
        JWT_SECRET,
        { expiresIn: JWT_EXPIRES_IN }
    );
    
    res.json({
        success: true,
        token: token,
        user: {
            id: user.id,
            username: user.username,
            role: user.role
        }
    });
});

app.post('/api/logout', authMiddleware, (req, res) => {
    res.json({ success: true, message: '退出成功' });
});

// 通用JSON文件读取函数(流式读取优化)
function readJsonFile(filename) {
    try {
        const filePath = path.join(DATA_PATH, filename);
        if (!fs.existsSync(filePath)) {
            return null;
        }
        const data = fs.readFileSync(filePath, 'utf8');
        return JSON.parse(data);
    } catch (error) {
        console.error(`Read ${filename} error:`, error);
        return null;
    }
}

// 通用JSON文件写入函数
function writeJsonFile(filename, data) {
    try {
        const filePath = path.join(DATA_PATH, filename);
        fs.writeFileSync(filePath, JSON.stringify(data, null, 2), 'utf8');
        return true;
    } catch (error) {
        console.error(`Write ${filename} error:`, error);
        return false;
    }
}

// 通道管理API
app.get('/api/channels', authMiddleware, (req, res) => {
    console.log('GET /api/channels request from user:', req.user.username);
    const channels = readJsonFile('channel.json');
    console.log('Channels data loaded:', channels ? channels.length : 0, 'channels');
    res.json({ success: true, data: channels || [] });
});

app.post('/api/channels', authMiddleware, (req, res) => {
    console.log('POST /api/channels request from user:', req.user.username);
    console.log('New channel data:', req.body);
    
    const channels = readJsonFile('channel.json') || [];
    const newChannel = req.body;
    channels.push(newChannel);
    
    if (writeJsonFile('channel.json', channels)) {
        console.log('Channel created successfully:', newChannel.channel_no);
        res.json({ success: true, data: newChannel, message: '通道创建成功' });
    } else {
        console.log('Channel creation failed');
        res.json({ success: false, message: '通道创建失败' });
    }
});

app.put('/api/channels/:no', authMiddleware, (req, res) => {
    console.log('PUT /api/channels/' + req.params.no + ' request from user:', req.user.username);
    console.log('Update channel data:', req.body);
    
    const channels = readJsonFile('channel.json') || [];
    const channelNo = parseInt(req.params.no);
    const index = channels.findIndex(c => c.channel_no === channelNo);
    
    if (index >= 0) {
        channels[index] = req.body;
        if (writeJsonFile('channel.json', channels)) {
            console.log('Channel updated successfully:', channelNo);
            res.json({ success: true, data: req.body, message: '通道更新成功' });
        } else {
            console.log('Channel update failed');
            res.json({ success: false, message: '通道更新失败' });
        }
    } else {
        console.log('Channel not found:', channelNo);
        res.json({ success: false, message: '通道不存在' });
    }
});

app.delete('/api/channels/:no', authMiddleware, (req, res) => {
    console.log('DELETE /api/channels/' + req.params.no + ' request from user:', req.user.username);
    
    const channels = readJsonFile('channel.json') || [];
    const channelNo = parseInt(req.params.no);
    const filteredChannels = channels.filter(c => c.channel_no !== channelNo);
    
    if (filteredChannels.length < channels.length) {
        if (writeJsonFile('channel.json', filteredChannels)) {
            console.log('Channel deleted successfully:', channelNo);
            res.json({ success: true, message: '通道删除成功' });
        } else {
            console.log('Channel deletion failed');
            res.json({ success: false, message: '通道删除失败' });
        }
    } else {
        console.log('Channel not found for deletion:', channelNo);
        res.json({ success: false, message: '通道不存在' });
    }
});

// 设备管理API
app.get('/api/devices', authMiddleware, (req, res) => {
    console.log('GET /api/devices request from user:', req.user.username);
    const devices = readJsonFile('device.json');
    console.log('Devices data loaded:', devices ? devices.length : 0, 'devices');
    res.json({ success: true, data: devices || [] });
});

app.post('/api/devices', authMiddleware, (req, res) => {
    console.log('POST /api/devices request from user:', req.user.username);
    console.log('New device data:', req.body);
    
    const devices = readJsonFile('device.json') || [];
    const newDevice = req.body;
    devices.push(newDevice);
    
    if (writeJsonFile('device.json', devices)) {
        console.log('Device created successfully:', newDevice.device_no);
        res.json({ success: true, data: newDevice, message: '设备创建成功' });
    } else {
        console.log('Device creation failed');
        res.json({ success: false, message: '设备创建失败' });
    }
});

app.put('/api/devices/:no', authMiddleware, (req, res) => {
    console.log('PUT /api/devices/' + req.params.no + ' request from user:', req.user.username);
    console.log('Update device data:', req.body);
    
    const devices = readJsonFile('device.json') || [];
    const deviceNo = parseInt(req.params.no);
    const index = devices.findIndex(d => d.device_no === deviceNo);
    
    if (index >= 0) {
        devices[index] = req.body;
        if (writeJsonFile('device.json', devices)) {
            console.log('Device updated successfully:', deviceNo);
            res.json({ success: true, data: req.body, message: '设备更新成功' });
        } else {
            console.log('Device update failed');
            res.json({ success: false, message: '设备更新失败' });
        }
    } else {
        console.log('Device not found:', deviceNo);
        res.json({ success: false, message: '设备不存在' });
    }
});

app.delete('/api/devices/:no', authMiddleware, (req, res) => {
    console.log('DELETE /api/devices/' + req.params.no + ' request from user:', req.user.username);
    
    const devices = readJsonFile('device.json') || [];
    const deviceNo = parseInt(req.params.no);
    const filteredDevices = devices.filter(d => d.device_no !== deviceNo);
    
    if (filteredDevices.length < devices.length) {
        if (writeJsonFile('device.json', filteredDevices)) {
            console.log('Device deleted successfully:', deviceNo);
            res.json({ success: true, message: '设备删除成功' });
        } else {
            console.log('Device deletion failed');
            res.json({ success: false, message: '设备删除失败' });
        }
    } else {
        console.log('Device not found for deletion:', deviceNo);
        res.json({ success: false, message: '设备不存在' });
    }
});

// 遥信管理API
app.get('/api/yx', authMiddleware, (req, res) => {
    console.log('GET /api/yx request from user:', req.user.username);
    const yx = readJsonFile('yx.json');
    console.log('YX data loaded:', yx ? yx.length : 0);
    res.json({ success: true, data: yx || [] });
});

app.post('/api/yx', authMiddleware, (req, res) => {
    console.log('POST /api/yx request from user:', req.user.username);
    const yx = readJsonFile('yx.json') || [];
    const newYX = req.body;
    yx.push(newYX);
    if (writeJsonFile('yx.json', yx)) {
        console.log('YX created successfully');
        res.json({ success: true, data: newYX, message: '遥信创建成功' });
    } else {
        res.json({ success: false, message: '遥信创建失败' });
    }
});

app.put('/api/yx/:index', authMiddleware, (req, res) => {
    console.log('PUT /api/yx/' + req.params.index + ' request from user:', req.user.username);
    const yx = readJsonFile('yx.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yx.length) {
        yx[index] = req.body;
        if (writeJsonFile('yx.json', yx)) {
            console.log('YX updated successfully:', index);
            res.json({ success: true, data: req.body, message: '遥信更新成功' });
        } else {
            res.json({ success: false, message: '遥信更新失败' });
        }
    } else {
        res.json({ success: false, message: '遥信不存在' });
    }
});

app.delete('/api/yx/:index', authMiddleware, (req, res) => {
    console.log('DELETE /api/yx/' + req.params.index + ' request from user:', req.user.username);
    const yx = readJsonFile('yx.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yx.length) {
        yx.splice(index, 1);
        if (writeJsonFile('yx.json', yx)) {
            console.log('YX deleted successfully:', index);
            res.json({ success: true, message: '遥信删除成功' });
        } else {
            res.json({ success: false, message: '遥信删除失败' });
        }
    } else {
        res.json({ success: false, message: '遥信不存在' });
    }
});

// 遥信置数API (人工置分/置合)
app.post('/api/yx/set', authMiddleware, async (req, res) => {
    console.log('POST /api/yx/set request received');
    console.log('Request body:', req.body);
    const { device_no, yx_no, value } = req.body;
    console.log('POST /api/yx/set request from user:', req.user.username, { device_no, yx_no, value });
    
    if (device_no === undefined || yx_no === undefined || value === undefined) {
        return res.json({ success: false, message: '参数不完整' });
    }
    
    try {
        const result = await sendToJavaDebugServer('/api/yx/set', { device_no, yx_no, value });
        if (result.success) {
            console.log('YX set value success:', { device_no, yx_no, value });
            res.json({ success: true, message: '置数成功' });
        } else {
            console.log('YX set value failed:', result.message);
            res.json({ success: false, message: result.message || '置数失败' });
        }
    } catch (error) {
        console.error('YX set value error:', error);
        res.json({ success: false, message: '置数失败: ' + error.message });
    }
});

// 遥测管理API
app.get('/api/yc', authMiddleware, (req, res) => {
    console.log('GET /api/yc request from user:', req.user.username);
    const yc = readJsonFile('yc.json');
    console.log('YC data loaded:', yc ? yc.length : 0);
    res.json({ success: true, data: yc || [] });
});

app.post('/api/yc', authMiddleware, (req, res) => {
    console.log('POST /api/yc request from user:', req.user.username);
    const yc = readJsonFile('yc.json') || [];
    const newYC = req.body;
    yc.push(newYC);
    if (writeJsonFile('yc.json', yc)) {
        console.log('YC created successfully');
        res.json({ success: true, data: newYC, message: '遥测创建成功' });
    } else {
        res.json({ success: false, message: '遥测创建失败' });
    }
});

app.put('/api/yc/:index', authMiddleware, (req, res) => {
    console.log('PUT /api/yc/' + req.params.index + ' request from user:', req.user.username);
    const yc = readJsonFile('yc.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yc.length) {
        yc[index] = req.body;
        if (writeJsonFile('yc.json', yc)) {
            console.log('YC updated successfully:', index);
            res.json({ success: true, data: req.body, message: '遥测更新成功' });
        } else {
            res.json({ success: false, message: '遥测更新失败' });
        }
    } else {
        res.json({ success: false, message: '遥测不存在' });
    }
});

app.delete('/api/yc/:index', authMiddleware, (req, res) => {
    console.log('DELETE /api/yc/' + req.params.index + ' request from user:', req.user.username);
    const yc = readJsonFile('yc.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yc.length) {
        yc.splice(index, 1);
        if (writeJsonFile('yc.json', yc)) {
            console.log('YC deleted successfully:', index);
            res.json({ success: true, message: '遥测删除成功' });
        } else {
            res.json({ success: false, message: '遥测删除失败' });
        }
    } else {
        res.json({ success: false, message: '遥测不存在' });
    }
});

// 遥控管理API
app.get('/api/yk', authMiddleware, (req, res) => {
    console.log('GET /api/yk request from user:', req.user.username);
    const yk = readJsonFile('yk.json');
    console.log('YK data loaded:', yk ? yk.length : 0);
    res.json({ success: true, data: yk || [] });
});

app.post('/api/yk', authMiddleware, (req, res) => {
    console.log('POST /api/yk request from user:', req.user.username);
    const yk = readJsonFile('yk.json') || [];
    const newYK = req.body;
    yk.push(newYK);
    if (writeJsonFile('yk.json', yk)) {
        console.log('YK created successfully');
        res.json({ success: true, data: newYK, message: '遥控创建成功' });
    } else {
        res.json({ success: false, message: '遥控创建失败' });
    }
});

app.put('/api/yk/:index', authMiddleware, (req, res) => {
    console.log('PUT /api/yk/' + req.params.index + ' request from user:', req.user.username);
    const yk = readJsonFile('yk.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yk.length) {
        yk[index] = req.body;
        if (writeJsonFile('yk.json', yk)) {
            console.log('YK updated successfully:', index);
            res.json({ success: true, data: req.body, message: '遥控更新成功' });
        } else {
            res.json({ success: false, message: '遥控更新失败' });
        }
    } else {
        res.json({ success: false, message: '遥控不存在' });
    }
});

app.delete('/api/yk/:index', authMiddleware, (req, res) => {
    console.log('DELETE /api/yk/' + req.params.index + ' request from user:', req.user.username);
    const yk = readJsonFile('yk.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < yk.length) {
        yk.splice(index, 1);
        if (writeJsonFile('yk.json', yk)) {
            console.log('YK deleted successfully:', index);
            res.json({ success: true, message: '遥控删除成功' });
        } else {
            res.json({ success: false, message: '遥控删除失败' });
        }
    } else {
        res.json({ success: false, message: '遥控不存在' });
    }
});

// 遥信转发管理API
app.get('/api/transyx', authMiddleware, (req, res) => {
    console.log('GET /api/transyx request from user:', req.user.username);
    const transyx = readJsonFile('transyx.json');
    console.log('TransYX data loaded:', transyx ? transyx.length : 0);
    res.json({ success: true, data: transyx || [] });
});

app.post('/api/transyx', authMiddleware, (req, res) => {
    console.log('POST /api/transyx request from user:', req.user.username);
    console.log('New TransYX data:', req.body);
    const transyx = readJsonFile('transyx.json') || [];
    const newTransYX = req.body;
    transyx.push(newTransYX);
    if (writeJsonFile('transyx.json', transyx)) {
        console.log('TransYX created successfully:', newTransYX.trans_no);
        res.json({ success: true, data: newTransYX, message: '转发创建成功' });
    } else {
        res.json({ success: false, message: '转发创建失败' });
    }
});

app.put('/api/transyx/:index', authMiddleware, (req, res) => {
    console.log('PUT /api/transyx/' + req.params.index + ' request from user:', req.user.username);
    console.log('Update TransYX data:', req.body);
    const transyx = readJsonFile('transyx.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < transyx.length) {
        transyx[index] = req.body;
        if (writeJsonFile('transyx.json', transyx)) {
            console.log('TransYX updated successfully:', index);
            res.json({ success: true, data: req.body, message: '转发更新成功' });
        } else {
            res.json({ success: false, message: '转发更新失败' });
        }
    } else {
        res.json({ success: false, message: '转发不存在' });
    }
});

app.delete('/api/transyx/:index', authMiddleware, (req, res) => {
    console.log('DELETE /api/transyx/' + req.params.index + ' request from user:', req.user.username);
    const transyx = readJsonFile('transyx.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < transyx.length) {
        transyx.splice(index, 1);
        if (writeJsonFile('transyx.json', transyx)) {
            console.log('TransYX deleted successfully:', index);
            res.json({ success: true, message: '转发删除成功' });
        } else {
            res.json({ success: false, message: '转发删除失败' });
        }
    } else {
        res.json({ success: false, message: '转发不存在' });
    }
});

// 遥测转发管理API
app.get('/api/transyc', authMiddleware, (req, res) => {
    console.log('GET /api/transyc request from user:', req.user.username);
    const transyc = readJsonFile('transyc.json');
    console.log('TransYC data loaded:', transyc ? transyc.length : 0);
    res.json({ success: true, data: transyc || [] });
});

app.post('/api/transyc', authMiddleware, (req, res) => {
    console.log('POST /api/transyc request from user:', req.user.username);
    console.log('New TransYC data:', req.body);
    const transyc = readJsonFile('transyc.json') || [];
    const newTransYC = req.body;
    transyc.push(newTransYC);
    if (writeJsonFile('transyc.json', transyc)) {
        console.log('TransYC created successfully:', newTransYC.trans_no);
        res.json({ success: true, data: newTransYC, message: '转发创建成功' });
    } else {
        res.json({ success: false, message: '转发创建失败' });
    }
});

app.put('/api/transyc/:index', authMiddleware, (req, res) => {
    console.log('PUT /api/transyc/' + req.params.index + ' request from user:', req.user.username);
    console.log('Update TransYC data:', req.body);
    const transyc = readJsonFile('transyc.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < transyc.length) {
        transyc[index] = req.body;
        if (writeJsonFile('transyc.json', transyc)) {
            console.log('TransYC updated successfully:', index);
            res.json({ success: true, data: req.body, message: '转发更新成功' });
        } else {
            res.json({ success: false, message: '转发更新失败' });
        }
    } else {
        res.json({ success: false, message: '转发不存在' });
    }
});

app.delete('/api/transyc/:index', authMiddleware, (req, res) => {
    console.log('DELETE /api/transyc/' + req.params.index + ' request from user:', req.user.username);
    const transyc = readJsonFile('transyc.json') || [];
    const index = parseInt(req.params.index);
    if (index >= 0 && index < transyc.length) {
        transyc.splice(index, 1);
        if (writeJsonFile('transyc.json', transyc)) {
            console.log('TransYC deleted successfully:', index);
            res.json({ success: true, message: '转发删除成功' });
        } else {
            res.json({ success: false, message: '转发删除失败' });
        }
    } else {
        res.json({ success: false, message: '转发不存在' });
    }
});

// 实时遥信数据接收API（来自Java端）
app.post('/api/realtime/yx', (req, res) => {
    const { device_no, yx_no, value } = req.body;
    
    if (device_no === undefined || yx_no === undefined || value === undefined) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    const key = `${device_no}-${yx_no}`;
    realtimeYXData.set(key, { device_no, yx_no, value, time: Date.now() });
    
    // 通过WebSocket推送给所有客户端
    const buffer = Buffer.alloc(8);
    buffer[0] = 0x59;
    buffer.writeUInt16BE(device_no, 1);
    buffer.writeUInt16BE(yx_no, 3);
    buffer[5] = value;
    
    let crc = 0;
    for (let i = 0; i < 6; i++) {
        crc ^= buffer[i];
    }
    buffer[6] = crc;
    
    wsConnections.forEach(ws => {
        if (ws.readyState === WebSocket.OPEN) {
            ws.send(buffer);
        }
    });
    
    res.json({ success: true });
});

// 实时遥测数据接收API（来自Java端）
app.post('/api/realtime/yc', (req, res) => {
    const { device_no, yc_no, value } = req.body;
    
    if (device_no === undefined || yc_no === undefined || value === undefined) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    const key = `${device_no}-${yc_no}`;
    realtimeYCData.set(key, { device_no, yc_no, value, time: Date.now() });
    
    // 通过WebSocket推送给所有客户端
    const buffer = Buffer.alloc(11);
    buffer[0] = 0x58;
    buffer.writeUInt16BE(device_no, 1);
    buffer.writeUInt16BE(yc_no, 3);
    buffer.writeFloatBE(value, 5);
    
    let crc = 0;
    for (let i = 0; i < 10; i++) {
        crc ^= buffer[i];
    }
    buffer[10] = crc;
    
    wsConnections.forEach(ws => {
        if (ws.readyState === WebSocket.OPEN) {
            ws.send(buffer);
        }
    });
    
    res.json({ success: true });
});

// 实时转发遥信数据接收API（来自Java端）
app.post('/api/realtime/transyx', (req, res) => {
    const { gateway_no, trans_no, yx_value } = req.body;
    
    if (gateway_no === undefined || trans_no === undefined || yx_value === undefined) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    // 通过WebSocket推送给所有客户端
    // 使用JSON格式推送转发遥信数据
    const transyxData = {
        type: 'transyx',
        gateway_no: gateway_no,
        trans_no: trans_no,
        yx_value: yx_value,
        time: Date.now()
    };
    
    wsConnections.forEach(ws => {
        if (ws.readyState === WebSocket.OPEN) {
            ws.send(JSON.stringify(transyxData));
        }
    });
    
    res.json({ success: true });
});

// 日志消息接收API（来自Java端)
app.post('/api/realtime/log', (req, res) => {
    const { message, time } = req.body;
    
    if (!message) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    const logData = {
        message: message,
        time: time || new Date().toISOString(),
        timestamp: Date.now()
    };
    
    console.log('Log received:', logData.message);
    
    // 通过WebSocket推送给所有客户端
    const logJson = JSON.stringify({ type: 'log', data: logData });
    wsConnections.forEach(ws => {
        if (ws.readyState === WebSocket.OPEN) {
            ws.send(logJson);
        }
    });
    
    res.json({ success: true });
});

let currentDebugChannel = 0;

// 调试命令API - 设置调试通道
app.post('/api/debug/set', authMiddleware, (req, res) => {
    const { channel_no } = req.body;
    
    if (channel_no === undefined || channel_no === null) {
        return res.status(400).json({ success: false, message: 'Invalid channel number' });
    }
    
    console.log('Debug command received, channel:', channel_no);
    currentDebugChannel = channel_no;
    
    // 通过HTTP POST请求发送到Java程序的调试服务器 (端口5009)
    const http = require('http');
    const options = {
        hostname: 'localhost',
        port: 5009,
        path: '/debug/set',
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'Content-Length': Buffer.byteLength(JSON.stringify({ channel_no }))
        }
    };
    
    const reqHttp = http.request(options, (response) => {
        let data = '';
        response.on('data', (chunk) => {
            data += chunk;
        });
        response.on('end', () => {
            console.log('Debug response received:', data);
            try {
                const result = JSON.parse(data);
                res.json(result);
            } catch (e) {
                res.json({ success: true, message: '调试命令已发送', channel_no: channel_no });
            }
        });
    });
    
    reqHttp.on('error', (error) => {
        console.error('Debug command error:', error);
        res.json({ success: false, message: '无法连接到Java程序，请确保程序已启动' });
    });
    
    reqHttp.setTimeout(3000, () => {
        reqHttp.destroy();
        res.json({ success: false, message: '连接超时' });
    });
    
    reqHttp.write(JSON.stringify({ channel_no }));
    reqHttp.end();
});

// 获取当前调试通道状态API
app.get('/api/debug/status', authMiddleware, (req, res) => {
    res.json({ success: true, debug_channel: currentDebugChannel || 0 });
});

// 通用函数：向Java调试服务器发送请求
function sendToJavaDebugServer(apiPath, data) {
    return new Promise((resolve, reject) => {
        const http = require('http');
        console.log('sendToJavaDebugServer: Sending request to http://localhost:5009' + apiPath);
        console.log('sendToJavaDebugServer: Data:', JSON.stringify(data));
        
        const options = {
            hostname: 'localhost',
            port: 5009,
            path: apiPath,
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Content-Length': Buffer.byteLength(JSON.stringify(data))
            }
        };
        
        const reqHttp = http.request(options, (response) => {
            console.log('sendToJavaDebugServer: Response status:', response.statusCode);
            let body = '';
            response.on('data', (chunk) => {
                body += chunk;
            });
            response.on('end', () => {
                console.log('sendToJavaDebugServer: Response body:', body);
                try {
                    const result = JSON.parse(body);
                    resolve(result);
                } catch (e) {
                    resolve({ success: true, message: '命令已发送' });
                }
            });
        });
        
        reqHttp.on('error', (error) => {
            console.error('sendToJavaDebugServer: Connection error:', error.message);
            reject(new Error('无法连接到Java程序，请确保程序已启动'));
        });
        
        reqHttp.setTimeout(3000, () => {
            console.error('sendToJavaDebugServer: Connection timeout');
            reqHttp.destroy();
            reject(new Error('连接超时'));
        });
        
        reqHttp.write(JSON.stringify(data));
        reqHttp.end();
    });
}

// 批量遥信数据接收API
app.post('/api/realtime/yxbatch', (req, res) => {
    const { data } = req.body;
    
    if (!data || !Array.isArray(data)) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    data.forEach(item => {
        const { device_no, yx_no, value } = item;
        if (device_no !== undefined && yx_no !== undefined && value !== undefined) {
            const key = `${device_no}-${yx_no}`;
            realtimeYXData.set(key, { device_no, yx_no, value, time: Date.now() });
            
            // 通过WebSocket推送给所有客户端
            const buffer = Buffer.alloc(8);
            buffer[0] = 0x59;
            buffer.writeUInt16BE(device_no, 1);
            buffer.writeUInt16BE(yx_no, 3);
            buffer[5] = value;
            
            let crc = 0;
            for (let i = 0; i < 6; i++) {
                crc ^= buffer[i];
            }
            buffer[6] = crc;
            
            wsConnections.forEach(ws => {
                if (ws.readyState === WebSocket.OPEN) {
                    ws.send(buffer);
                }
            });
        }
    });
    
    res.json({ success: true });
});

// 批量遥测数据接收API
app.post('/api/realtime/ycbatch', (req, res) => {
    const { data } = req.body;
    
    if (!data || !Array.isArray(data)) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    data.forEach(item => {
        const { device_no, yc_no, value } = item;
        if (device_no !== undefined && yc_no !== undefined && value !== undefined) {
            const key = `${device_no}-${yc_no}`;
            realtimeYCData.set(key, { device_no, yc_no, value, time: Date.now() });
            
            // 通过WebSocket推送给所有客户端
            const buffer = Buffer.alloc(11);
            buffer[0] = 0x58;
            buffer.writeUInt16BE(device_no, 1);
            buffer.writeUInt16BE(yc_no, 3);
            buffer.writeFloatBE(value, 5);
            
            let crc = 0;
            for (let i = 0; i < 10; i++) {
                crc ^= buffer[i];
            }
            buffer[10] = crc;
            
            wsConnections.forEach(ws => {
                if (ws.readyState === WebSocket.OPEN) {
                    ws.send(buffer);
                }
            });
        }
    });
    
    res.json({ success: true });
});

// 批量转发遥信数据接收API
app.post('/api/realtime/transyxbatch', (req, res) => {
    const { data } = req.body;
    
    if (!data || !Array.isArray(data)) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    data.forEach(item => {
        const { gateway_no, trans_no, yx_value, need_upload, value_valid } = item;
        if (gateway_no !== undefined && trans_no !== undefined && yx_value !== undefined) {
            const key = `${gateway_no}-${trans_no}`;
            realtimeTransYXData.set(key, { gateway_no, trans_no, yx_value, need_upload, value_valid, time: Date.now() });
            
            // 通过WebSocket推送给所有客户端
            const buffer = Buffer.alloc(10);
            buffer[0] = 0x54;
            buffer[1] = 0x59;
            buffer.writeUInt16BE(gateway_no, 2);
            buffer.writeUInt16BE(trans_no, 4);
            buffer[6] = yx_value;
            buffer[7] = need_upload ? 1 : 0;
            buffer[8] = value_valid ? 1 : 0;
            
            let crc = 0;
            for (let i = 0; i < 9; i++) {
                crc ^= buffer[i];
            }
            buffer[9] = crc;
            
            wsConnections.forEach(ws => {
                if (ws.readyState === WebSocket.OPEN) {
                    ws.send(buffer);
                }
            });
        }
    });
    
    res.json({ success: true });
});

// 批量转发遥测数据接收API
app.post('/api/realtime/transycbatch', (req, res) => {
    const { data } = req.body;
    
    if (!data || !Array.isArray(data)) {
        return res.status(400).json({ success: false, message: 'Invalid data' });
    }
    
    data.forEach(item => {
        const { gateway_no, trans_no, yc_value, need_upload, value_valid } = item;
        if (gateway_no !== undefined && trans_no !== undefined && yc_value !== undefined) {
            const key = `${gateway_no}-${trans_no}`;
            realtimeTransYCData.set(key, { gateway_no, trans_no, yc_value, need_upload, value_valid, time: Date.now() });
            
            // 通过WebSocket推送给所有客户端
            const buffer = Buffer.alloc(15);
            buffer[0] = 0x54;
            buffer[1] = 0x43;
            buffer.writeUInt16BE(gateway_no, 2);
            buffer.writeUInt16BE(trans_no, 4);
            buffer.writeFloatBE(yc_value, 6);
            buffer[10] = need_upload ? 1 : 0;
            buffer[11] = value_valid ? 1 : 0;
            
            let crc = 0;
            for (let i = 0; i < 12; i++) {
                crc ^= buffer[i];
            }
            buffer[12] = crc;
            
            wsConnections.forEach(ws => {
                if (ws.readyState === WebSocket.OPEN) {
                    ws.send(buffer);
                }
            });
        }
    });
    
    res.json({ success: true });
});

// 数据类型与文件名映射
const DATA_FILES = {
    channels: 'channel.json',
    devices: 'device.json',
    yx: 'yx.json',
    yc: 'yc.json',
    yk: 'yk.json',
    transyx: 'transyx.json',
    transyc: 'transyc.json'
};

// 备份目录
const BACKUP_DIR = path.join(DATA_PATH, 'backup');

// 确保备份目录存在
function ensureBackupDir() {
    if (!fs.existsSync(BACKUP_DIR)) {
        fs.mkdirSync(BACKUP_DIR, { recursive: true });
    }
}

// 创建数据备份
function createBackup(type) {
    ensureBackupDir();
    const fileName = DATA_FILES[type];
    if (!fileName) {
        return null;
    }
    
    const srcFile = path.join(DATA_PATH, fileName);
    if (!fs.existsSync(srcFile)) {
        return null;
    }
    
    const timestamp = new Date().toISOString().replace(/[:.]/g, '-');
    const backupName = `${type}_${timestamp}.json`;
    const backupFile = path.join(BACKUP_DIR, backupName);
    
    try {
        fs.copyFileSync(srcFile, backupFile);
        return backupName;
    } catch (error) {
        console.error('Create backup error:', error);
        return null;
    }
}

// 获取备份列表
app.get('/api/backup/list', authMiddleware, (req, res) => {
    console.log('GET /api/backup/list request from user:', req.user.username);
    ensureBackupDir();
    
    try {
        const files = fs.readdirSync(BACKUP_DIR)
            .filter(f => f.endsWith('.json'))
            .map(f => {
                const stat = fs.statSync(path.join(BACKUP_DIR, f));
                return {
                    name: f,
                    size: stat.size,
                    time: stat.mtime.toISOString()
                };
            })
            .sort((a, b) => new Date(b.time) - new Date(a.time));
        
        res.json({ success: true, data: files });
    } catch (error) {
        console.error('List backup error:', error);
        res.json({ success: false, message: '获取备份列表失败' });
    }
});

// 从备份恢复数据
app.post('/api/backup/restore', authMiddleware, (req, res) => {
    console.log('POST /api/backup/restore request from user:', req.user.username);
    const { backupName } = req.body;
    
    if (!backupName) {
        return res.json({ success: false, message: '请指定备份文件' });
    }
    
    const backupFile = path.join(BACKUP_DIR, backupName);
    if (!fs.existsSync(backupFile)) {
        return res.json({ success: false, message: '备份文件不存在' });
    }
    
    try {
        // 从文件名中提取数据类型
        let dataType = null;
        for (const type of Object.keys(DATA_FILES)) {
            if (backupName.startsWith(type + '_')) {
                dataType = type;
                break;
            }
        }
        
        if (!dataType) {
            return res.json({ success: false, message: '无法识别备份文件类型' });
        }
        
        const targetFile = path.join(DATA_PATH, DATA_FILES[dataType]);
        
        // 先备份当前数据（恢复前也做一次备份，防止恢复错误）
        const currentBackup = createBackup(dataType);
        console.log('Created pre-restore backup:', currentBackup);
        
        // 恢复备份
        fs.copyFileSync(backupFile, targetFile);
        
        res.json({ success: true, message: '恢复成功' });
    } catch (error) {
        console.error('Restore backup error:', error);
        res.json({ success: false, message: '恢复失败: ' + error.message });
    }
});

// 删除备份
app.delete('/api/backup/:name', authMiddleware, (req, res) => {
    console.log('DELETE /api/backup/' + req.params.name + ' request from user:', req.user.username);
    const backupName = req.params.name;
    
    const backupFile = path.join(BACKUP_DIR, backupName);
    if (!fs.existsSync(backupFile)) {
        return res.json({ success: false, message: '备份文件不存在' });
    }
    
    try {
        fs.unlinkSync(backupFile);
        res.json({ success: true, message: '删除成功' });
    } catch (error) {
        console.error('Delete backup error:', error);
        res.json({ success: false, message: '删除失败' });
    }
});

// 导出数据（返回JSON，前端转Excel）
app.get('/api/export/:type', authMiddleware, (req, res) => {
    const type = req.params.type;
    console.log('GET /api/export/' + type + ' request from user:', req.user.username);
    
    const fileName = DATA_FILES[type];
    if (!fileName) {
        return res.json({ success: false, message: '不支持的数据类型' });
    }
    
    const data = readJsonFile(fileName);
    res.json({ success: true, data: data || [], type: type });
});

// 导入数据（接收JSON数据，备份后写入）
app.post('/api/import/:type', authMiddleware, (req, res) => {
    const type = req.params.type;
    const { data } = req.body;
    console.log('POST /api/import/' + type + ' request from user:', req.user.username);
    
    const fileName = DATA_FILES[type];
    if (!fileName) {
        return res.json({ success: false, message: '不支持的数据类型' });
    }
    
    if (!data || !Array.isArray(data)) {
        return res.json({ success: false, message: '数据格式错误' });
    }
    
    try {
        // 导入前先备份
        const backupName = createBackup(type);
        console.log('Created backup before import:', backupName);
        
        // 写入新数据（原子写入：先写临时文件，再替换）
        const targetFile = path.join(DATA_PATH, fileName);
        const tempFile = targetFile + '.tmp';
        
        fs.writeFileSync(tempFile, JSON.stringify(data, null, 2), 'utf8');
        fs.renameSync(tempFile, targetFile);
        
        res.json({ 
            success: true, 
            message: '导入成功',
            backup: backupName,
            count: data.length
        });
    } catch (error) {
        console.error('Import error:', error);
        res.json({ success: false, message: '导入失败: ' + error.message });
    }
});

// 错误处理
app.use((err, req, res, next) => {
    console.error('Server error:', err);
    res.status(500).json({ success: false, message: '服务器内部错误' });
});

// 启动服务器前初始化用户数据
console.log('Initializing user authentication data...');
loadUsers();

// 创建HTTP服务器
const server = http.createServer(app);

// 创建WebSocket服务器
const wss = new WebSocket.Server({ server });

// 存储当前WebSocket连接
const wsConnections = new Set();

// 创建实时数据模拟器（暂时禁用，使用Java端真实数据）
const dataSimulator = null; // new RealtimeDataSimulator();

// 存储最新遥信遥测数据（供前端查询）
const realtimeYXData = new Map();
const realtimeYCData = new Map();
const realtimeTransYXData = new Map();
const realtimeTransYCData = new Map();

// WebSocket连接处理
wss.on('connection', (ws, req) => {
    console.log('WebSocket connection established');
    wsConnections.add(ws);
    
    ws.on('message', (message) => {
        console.log('WebSocket message received:', message.toString());
    });
    
    ws.on('close', () => {
        console.log('WebSocket connection closed');
        wsConnections.delete(ws);
    });
    
    ws.on('error', (error) => {
        console.error('WebSocket error:', error);
        wsConnections.delete(ws);
    });
});

// 启动服务器
server.listen(PORT, () => {
    console.log(`MY2000 Web管理系统启动成功`);
    console.log(`访问地址: http://localhost:${PORT}`);
    console.log(`内存限制: 128MB`);
    console.log(`最大连接数: ${MAX_CONNECTIONS}`);
    console.log(`提示: ARM设备部署时可将端口改为80(需要root权限)`);
    
    // 暂时禁用实时数据模拟器，使用Java端真实数据
    // if (dataSimulator) {
    //     dataSimulator.init(wsConnections);
    //     dataSimulator.start(1000);
    // }
});

// 内存监控
setInterval(() => {
    const memoryUsage = process.memoryUsage();
    const heapUsedMB = Math.round(memoryUsage.heapUsed / 1024 / 1024);
    console.log(`内存使用: ${heapUsedMB}MB`);
    
    if (heapUsedMB > 100) {
        console.warn(`内存使用超过100MB,建议重启服务`);
    }
}, 60000); // 每60秒检查一次