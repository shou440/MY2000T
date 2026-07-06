// 登录页面JavaScript逻辑

// 页面加载完成后初始化
document.addEventListener('DOMContentLoaded', function() {
    const loginForm = document.getElementById('loginForm');
    
    loginForm.addEventListener('submit', async function(e) {
        e.preventDefault();
        
        const username = document.getElementById('username').value.trim();
        const password = document.getElementById('password').value.trim();
        
        if (!username || !password) {
            showError('请输入用户名和密码');
            return;
        }
        
        hideError();
        
        // 显示加载状态
        const loginBtn = loginForm.querySelector('.login-button');
        const originalText = loginBtn.textContent;
        loginBtn.textContent = '登录中...';
        loginBtn.disabled = true;
        
        // 执行登录
        try {
            const result = await login(username, password);
            
            if (result.success) {
                // 登录成功，跳转到主页面
                window.location.href = 'index.html';
            } else {
                showError(result.message);
                loginBtn.textContent = originalText;
                loginBtn.disabled = false;
            }
        } catch (error) {
            console.error('Login error:', error);
            showError('登录失败，请检查网络连接');
            loginBtn.textContent = originalText;
            loginBtn.disabled = false;
        }
    });
});

// 登录函数
async function login(username, password) {
    try {
        const response = await fetch('/api/login', {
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
            // 保存Token和用户信息到LocalStorage
            localStorage.setItem('auth_token', data.token);
            localStorage.setItem('user_info', JSON.stringify(data.user));
            return { success: true };
        } else {
            return { success: false, message: data.message || '登录失败' };
        }
    } catch (error) {
        console.error('Login request error:', error);
        return { success: false, message: '网络错误，请检查连接' };
    }
}

// 显示错误消息
function showError(message) {
    const errorElement = document.getElementById('errorMessage');
    if (errorElement) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
        
        // 5秒后自动隐藏
        setTimeout(() => {
            hideError();
        }, 5000);
    }
}

// 隐藏错误消息
function hideError() {
    const errorElement = document.getElementById('errorMessage');
    if (errorElement) {
        errorElement.style.display = 'none';
    }
}

// 检查记住密码
document.addEventListener('DOMContentLoaded', function() {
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
});