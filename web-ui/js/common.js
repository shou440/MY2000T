// 通用工具函数

const Utils = {
    // 格式化时间
    formatTime: function(timestamp) {
        const date = new Date(timestamp);
        const year = date.getFullYear();
        const month = String(date.getMonth() + 1).padStart(2, '0');
        const day = String(date.getDate()).padStart(2, '0');
        const hours = String(date.getHours()).padStart(2, '0');
        const minutes = String(date.getMinutes()).padStart(2, '0');
        const seconds = String(date.getSeconds()).padStart(2, '0');
        return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
    },
    
    // 格式化数字
    formatNumber: function(num, decimals = 2) {
        if (isNaN(num)) return '0.00';
        return Number(num).toFixed(decimals);
    },
    
    // 显示错误消息
    showError: function(elementId, message) {
        const errorElement = document.getElementById(elementId);
        if (errorElement) {
            errorElement.textContent = message;
            errorElement.style.display = 'block';
            setTimeout(() => {
                errorElement.style.display = 'none';
            }, 5000);
        }
    },
    
    // 隐藏错误消息
    hideError: function(elementId) {
        const errorElement = document.getElementById(elementId);
        if (errorElement) {
            errorElement.style.display = 'none';
        }
    },
    
    // 显示加载状态
    showLoading: function(element) {
        if (element) {
            element.innerHTML = '<div class="loading">加载中...</div>';
        }
    },
    
    // 确认对话框
    confirm: function(message) {
        return window.confirm(message);
    },
    
    // 验证JWT Token
    isValidToken: function(token) {
        if (!token) return false;
        try {
            const payload = JSON.parse(atob(token.split('.')[1]));
            return payload.exp > Date.now() / 1000;
        } catch (e) {
            return false;
        }
    },
    
    // 从LocalStorage获取Token
    getToken: function() {
        return localStorage.getItem('auth_token');
    },
    
    // 设置Token到LocalStorage
    setToken: function(token) {
        localStorage.setItem('auth_token', token);
    },
    
    // 清除Token
    clearToken: function() {
        localStorage.removeItem('auth_token');
        localStorage.removeItem('user_info');
    },
    
    // 获取用户信息
    getUserInfo: function() {
        const userInfo = localStorage.getItem('user_info');
        return userInfo ? JSON.parse(userInfo) : null;
    },
    
    // 设置用户信息
    setUserInfo: function(userInfo) {
        localStorage.setItem('user_info', JSON.stringify(userInfo));
    },
    
    // 检查是否已登录
    isLoggedIn: function() {
        const token = this.getToken();
        return token && this.isValidToken(token);
    },
    
    // 更新当前时间显示
    updateCurrentTime: function() {
        const timeElement = document.getElementById('currentTime');
        if (timeElement) {
            timeElement.textContent = this.formatTime(Date.now());
        }
    },
    
    // 定时更新时间
    startTimeUpdater: function() {
        this.updateCurrentTime();
        setInterval(() => {
            this.updateCurrentTime();
        }, 1000);
    },
    
    // 页面跳转
    redirectToLogin: function() {
        window.location.href = 'login.html';
    },
    
    redirectToMain: function() {
        window.location.href = 'index.html';
    }
};

// 导出Utils对象
window.Utils = Utils;