// 认证模块

const Auth = {
    // API基础地址
    API_BASE: window.location.origin + '/api',
    
    // 登录
    login: async function(username, password) {
        try {
            const response = await fetch(`${this.API_BASE}/login`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    username: username,
                    password: password
                })
            });
            
            const data = await response.json();
            
            if (data.success) {
                Utils.setToken(data.token);
                Utils.setUserInfo(data.user);
                return { success: true };
            } else {
                return { success: false, message: data.message || '登录失败' };
            }
        } catch (error) {
            console.error('Login error:', error);
            return { success: false, message: '网络错误,请检查连接' };
        }
    },
    
    // 退出登录
    logout: async function() {
        try {
            const token = Utils.getToken();
            if (token) {
                await fetch(`${this.API_BASE}/logout`, {
                    method: 'POST',
                    headers: {
                        'Authorization': `Bearer ${token}`
                    }
                });
            }
        } catch (error) {
            console.error('Logout error:', error);
        }
        
        // 清除本地存储
        Utils.clearToken();
        Utils.redirectToLogin();
    },
    
    // 检查登录状态
    checkLoginStatus: function() {
        if (!Utils.isLoggedIn()) {
            Utils.redirectToLogin();
            return false;
        }
        return true;
    },
    
    // 获取认证Headers
    getAuthHeaders: function() {
        const token = Utils.getToken();
        return {
            'Authorization': `Bearer ${token}`,
            'Content-Type': 'application/json'
        };
    }
};

// 登录页面初始化
function initLoginPage() {
    const loginForm = document.getElementById('loginForm');
    const errorMessage = document.getElementById('errorMessage');
    
    loginForm.addEventListener('submit', async function(e) {
        e.preventDefault();
        
        const username = document.getElementById('username').value.trim();
        const password = document.getElementById('password').value.trim();
        
        if (!username || !password) {
            Utils.showError('errorMessage', '请输入用户名和密码');
            return;
        }
        
        Utils.hideError('errorMessage');
        
        // 显示加载状态
        const loginBtn = loginForm.querySelector('.login-button');
        const originalText = loginBtn.textContent;
        loginBtn.textContent = '登录中...';
        loginBtn.disabled = true;
        
        // 执行登录
        const result = await Auth.login(username, password);
        
        if (result.success) {
            Utils.redirectToMain();
        } else {
            Utils.showError('errorMessage', result.message);
            loginBtn.textContent = originalText;
            loginBtn.disabled = false;
        }
    });
    
    // 检查记住密码
    const rememberMe = document.getElementById('rememberMe');
    const savedUsername = localStorage.getItem('saved_username');
    
    if (savedUsername && rememberMe) {
        document.getElementById('username').value = savedUsername;
        rememberMe.checked = true;
    }
    
    // 保存用户名到localStorage(如果勾选记住密码)
    rememberMe.addEventListener('change', function() {
        if (this.checked) {
            const username = document.getElementById('username').value.trim();
            if (username) {
                localStorage.setItem('saved_username', username);
            }
        } else {
            localStorage.removeItem('saved_username');
        }
    });
}

// 主页面初始化
function initMainPage() {
    // 检查登录状态
    if (!Auth.checkLoginStatus()) {
        return;
    }
    
    // 显示用户名
    const userInfo = Utils.getUserInfo();
    if (userInfo) {
        document.getElementById('currentUsername').textContent = userInfo.username;
    }
    
    // 启动时间更新器
    Utils.startTimeUpdater();
    
    // 退出按钮
    const logoutBtn = document.getElementById('logoutBtn');
    logoutBtn.addEventListener('click', function() {
        if (Utils.confirm('确定要退出登录吗?')) {
            Auth.logout();
        }
    });
    
    // 导航菜单
    const menuItems = document.querySelectorAll('.menu-item');
    menuItems.forEach(item => {
        item.addEventListener('click', function() {
            const page = this.getAttribute('data-page');
            showPage(page);
        });
    });
    
    // 默认加载通道页面
    showPage('channels');
}

// 显示页面
function showPage(pageName) {
    // 移除所有active状态
    document.querySelectorAll('.menu-item').forEach(item => {
        item.classList.remove('active');
    });
    
    document.querySelectorAll('.page-content').forEach(page => {
        page.classList.remove('active');
    });
    
    // 设置当前active状态
    const menuItem = document.querySelector(`.menu-item[data-page="${pageName}"]`);
    if (menuItem) {
        menuItem.classList.add('active');
    }
    
    const pageElement = document.getElementById(`${pageName}Page`);
    if (pageElement) {
        pageElement.classList.add('active');
    }
    
    // 加载页面数据
    switch(pageName) {
        case 'channels':
            if (typeof loadChannelsData === 'function') {
                loadChannelsData();
            } else {
                console.error('loadChannelsData is not defined');
            }
            break;
        case 'devices':
            if (typeof loadDevicesData === 'function') {
                loadDevicesData();
            } else {
                console.error('loadDevicesData is not defined');
            }
            break;
        case 'yx':
            console.log('Checking loadYXData...');
            console.log('typeof loadYXData:', typeof loadYXData);
            console.log('window.loadYXData:', window.loadYXData);
            if (typeof loadYXData === 'function') {
                loadYXData();
            } else {
                console.error('loadYXData is not defined');
                alert('遥信模块加载失败，请刷新页面重试');
            }
            break;
        case 'yc':
            console.log('Checking loadYCData...');
            console.log('typeof loadYCData:', typeof loadYCData);
            console.log('window.loadYCData:', window.loadYCData);
            if (typeof loadYCData === 'function') {
                loadYCData();
            } else {
                console.error('loadYCData is not defined');
                alert('遥测模块加载失败，请刷新页面重试');
            }
            break;
        case 'yk':
            console.log('Checking loadYKData...');
            console.log('typeof loadYKData:', typeof loadYKData);
            console.log('window.loadYKData:', window.loadYKData);
            if (typeof loadYKData === 'function') {
                loadYKData();
            } else {
                console.error('loadYKData is not defined');
                alert('遥控模块加载失败，请刷新页面重试');
            }
            break;
        case 'transyx':
            console.log('Checking loadTransyxData...');
            console.log('typeof loadTransyxData:', typeof loadTransyxData);
            if (typeof loadTransyxData === 'function') {
                loadTransyxData();
            } else {
                console.error('loadTransyxData is not defined');
                alert('遥信转发模块加载失败，请刷新页面重试');
            }
            break;
        case 'transyc':
            console.log('Checking loadTransycData...');
            console.log('typeof loadTransycData:', typeof loadTransycData);
            if (typeof loadTransycData === 'function') {
                loadTransycData();
            } else {
                console.error('loadTransycData is not defined');
                alert('遥测转发模块加载失败，请刷新页面重试');
            }
            break;
        case 'dataManage':
            console.log('Checking initDataManagePage...');
            console.log('typeof initDataManagePage:', typeof initDataManagePage);
            if (typeof initDataManagePage === 'function') {
                initDataManagePage();
            } else {
                console.error('initDataManagePage is not defined');
            }
            break;
        case 'log':
            console.log('Checking initLogPage...');
            console.log('typeof initLogPage:', typeof initLogPage);
            if (typeof initLogPage === 'function') {
                initLogPage();
            } else {
                console.error('initLogPage is not defined');
            }
            break;
    }
}

// 导出Auth对象
window.Auth = Auth;
window.initLoginPage = initLoginPage;
window.initMainPage = initMainPage;
window.showPage = showPage;