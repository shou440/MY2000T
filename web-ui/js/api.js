// API调用模块

const API = {
    BASE_URL: window.location.origin + '/api',
    
    // 通用请求方法
    request: async function(endpoint, method = 'GET', data = null) {
        const headers = Auth.getAuthHeaders();
        const options = {
            method: method,
            headers: headers
        };
        
        if (data && method !== 'GET') {
            options.body = JSON.stringify(data);
        }
        
        try {
            const response = await fetch(`${this.BASE_URL}${endpoint}`, options);
            const result = await response.json();
            
            if (response.status === 401) {
                // Token过期,跳转到登录
                Utils.clearToken();
                Utils.redirectToLogin();
                return { success: false, message: '认证失败' };
            }
            
            return result;
        } catch (error) {
            console.error('API request error:', error);
            return { success: false, message: '网络请求失败' };
        }
    },
    
    // 通道管理API
    getChannels: async function() {
        return await this.request('/channels');
    },
    
    createChannel: async function(channelData) {
        return await this.request('/channels', 'POST', channelData);
    },
    
    updateChannel: async function(channelNo, channelData) {
        return await this.request(`/channels/${channelNo}`, 'PUT', channelData);
    },
    
    deleteChannel: async function(channelNo) {
        return await this.request(`/channels/${channelNo}`, 'DELETE');
    },
    
    // 设备管理API
    getDevices: async function() {
        return await this.request('/devices');
    },
    
    createDevice: async function(deviceData) {
        return await this.request('/devices', 'POST', deviceData);
    },
    
    updateDevice: async function(deviceNo, deviceData) {
        return await this.request(`/devices/${deviceNo}`, 'PUT', deviceData);
    },
    
    deleteDevice: async function(deviceNo) {
        return await this.request(`/devices/${deviceNo}`, 'DELETE');
    },
    
    // 遥信管理API
    getYX: async function() {
        return await this.request('/yx');
    },
    
    createYX: async function(yxData) {
        return await this.request('/yx', 'POST', yxData);
    },
    
    updateYX: async function(yxIndex, yxData) {
        return await this.request(`/yx/${yxIndex}`, 'PUT', yxData);
    },
    
    deleteYX: async function(yxIndex) {
        return await this.request(`/yx/${yxIndex}`, 'DELETE');
    },
    
    setYXValue: async function(deviceNo, yxNo, value) {
        return await this.request('/yx/set', 'POST', {
            device_no: deviceNo,
            yx_no: yxNo,
            value: value
        });
    },
    
    // 遥测管理API
    getYC: async function() {
        return await this.request('/yc');
    },
    
    createYC: async function(ycData) {
        return await this.request('/yc', 'POST', ycData);
    },
    
    updateYC: async function(ycIndex, ycData) {
        return await this.request(`/yc/${ycIndex}`, 'PUT', ycData);
    },
    
    deleteYC: async function(ycIndex) {
        return await this.request(`/yc/${ycIndex}`, 'DELETE');
    },
    
    // 遥控管理API
    getYK: async function() {
        return await this.request('/yk');
    },
    
    createYK: async function(ykData) {
        return await this.request('/yk', 'POST', ykData);
    },
    
    updateYK: async function(ykIndex, ykData) {
        return await this.request(`/yk/${ykIndex}`, 'PUT', ykData);
    },
    
    deleteYK: async function(ykIndex) {
        return await this.request(`/yk/${ykIndex}`, 'DELETE');
    },
    
    // 遥信转发管理API
    getTransYX: async function() {
        return await this.request('/transyx');
    },
    
    createTransYX: async function(transyxData) {
        return await this.request('/transyx', 'POST', transyxData);
    },
    
    updateTransYX: async function(transyxIndex, transyxData) {
        return await this.request(`/transyx/${transyxIndex}`, 'PUT', transyxData);
    },
    
    deleteTransYX: async function(transyxIndex) {
        return await this.request(`/transyx/${transyxIndex}`, 'DELETE');
    },
    
    // 遥测转发管理API
    getTransYC: async function() {
        return await this.request('/transyc');
    },
    
    createTransYC: async function(transycData) {
        return await this.request('/transyc', 'POST', transycData);
    },
    
    updateTransYC: async function(transycIndex, transycData) {
        return await this.request(`/transyc/${transycIndex}`, 'PUT', transycData);
    },
    
    deleteTransYC: async function(transycIndex) {
        return await this.request(`/transyc/${transycIndex}`, 'DELETE');
    },
    
    // 数据导出导入API
    exportData: async function(type) {
        return await this.request(`/export/${type}`);
    },
    
    importData: async function(type, data) {
        return await this.request(`/import/${type}`, 'POST', { data: data });
    },
    
    // 备份管理API
    getBackupList: async function() {
        return await this.request('/backup/list');
    },
    
    restoreBackup: async function(backupName) {
        return await this.request('/backup/restore', 'POST', { backupName: backupName });
    },
    
    deleteBackup: async function(backupName) {
        return await this.request(`/backup/${backupName}`, 'DELETE');
    },
    
    // 调试相关API
    setDebugChannel: async function(channelNo) {
        return await this.request('/debug/set', 'POST', { channel_no: channelNo });
    },
    
    getDebugStatus: async function() {
        return await this.request('/debug/status');
    }
};

// 导出API对象
window.API = API;