// 实时数据模拟模块
// 模拟系统遥信、遥测数据的实时采集和推送

const WebSocket = require('ws');

class RealtimeDataSimulator {
    constructor() {
        this.yxData = {};
        this.ycData = {};
        this.intervalId = null;
        this.wsConnections = null;
    }

    init(connections) {
        this.wsConnections = connections;
        this.loadInitialData();
    }

    loadInitialData() {
        const fs = require('fs');
        const path = require('path');
        const DATA_PATH = path.join(__dirname, '../config');

        const yxFile = path.join(DATA_PATH, 'yx.json');
        if (fs.existsSync(yxFile)) {
            try {
                const data = JSON.parse(fs.readFileSync(yxFile, 'utf8'));
                data.forEach(yx => {
                    const key = `${yx.device_no}-${yx.yx_no}`;
                    this.yxData[key] = {
                        device_no: yx.device_no,
                        yx_no: yx.yx_no,
                        value: Math.random() > 0.7 ? 1 : 0
                    };
                });
            } catch (e) {
                console.error('Load YX data error:', e);
            }
        }

        const ycFile = path.join(DATA_PATH, 'yc.json');
        if (fs.existsSync(ycFile)) {
            try {
                const data = JSON.parse(fs.readFileSync(ycFile, 'utf8'));
                data.forEach(yc => {
                    const key = `${yc.device_no}-${yc.yc_no}`;
                    this.ycData[key] = {
                        device_no: yc.device_no,
                        yc_no: yc.yc_no,
                        value: parseFloat(yc.yc_value) || 0
                    };
                });
            } catch (e) {
                console.error('Load YC data error:', e);
            }
        }

        console.log('Realtime data simulator initialized');
        console.log('YX points:', Object.keys(this.yxData).length);
        console.log('YC points:', Object.keys(this.ycData).length);
    }

    generateYxBinary(deviceNo, yxNo, value) {
        const buffer = Buffer.alloc(8);
        buffer[0] = 0x59;
        buffer.writeUInt16BE(deviceNo, 1);
        buffer.writeUInt16BE(yxNo, 3);
        buffer[4] = value;
        
        let crc = 0;
        for (let i = 0; i < 5; i++) {
            crc ^= buffer[i];
        }
        buffer[5] = crc;
        
        return buffer;
    }

    generateYcBinary(deviceNo, ycNo, value) {
        const buffer = Buffer.alloc(11);
        buffer[0] = 0x58;
        buffer.writeUInt16BE(deviceNo, 1);
        buffer.writeUInt16BE(ycNo, 3);
        buffer.writeFloatBE(value, 5);
        
        let crc = 0;
        for (let i = 0; i < 10; i++) {
            crc ^= buffer[i];
        }
        buffer[10] = crc;
        
        return buffer;
    }

    sendBinaryData(buffer) {
        if (!this.wsConnections) return;
        
        this.wsConnections.forEach(ws => {
            if (ws.readyState === WebSocket.OPEN) {
                ws.send(buffer);
            }
        });
    }

    simulateData() {
        Object.values(this.yxData).forEach(yx => {
            if (Math.random() < 0.05) {
                yx.value = yx.value === 0 ? 1 : 0;
                const buffer = this.generateYxBinary(yx.device_no, yx.yx_no, yx.value);
                this.sendBinaryData(buffer);
            }
        });

        Object.values(this.ycData).forEach(yc => {
            if (Math.random() < 0.1) {
                const variation = (Math.random() - 0.5) * 10;
                yc.value = Math.max(0, Math.min(1000, yc.value + variation));
                const buffer = this.generateYcBinary(yc.device_no, yc.yc_no, yc.value);
                this.sendBinaryData(buffer);
            }
        });
    }

    start(interval = 1000) {
        if (this.intervalId) {
            clearInterval(this.intervalId);
        }
        this.intervalId = setInterval(() => {
            this.simulateData();
        }, interval);
        console.log('Realtime data simulator started, interval:', interval);
    }

    stop() {
        if (this.intervalId) {
            clearInterval(this.intervalId);
            this.intervalId = null;
        }
        console.log('Realtime data simulator stopped');
    }
}

module.exports = RealtimeDataSimulator;
