// 主JavaScript文件

// 菜单组展开/折叠
function toggleMenuGroup(header) {
    const group = header.parentElement;
    if (group.classList.contains('collapsed')) {
        group.classList.remove('collapsed');
    } else {
        group.classList.add('collapsed');
    }
}

// 页面加载完成后初始化
document.addEventListener('DOMContentLoaded', function() {
    // 根据当前页面路径初始化
    const currentPath = window.location.pathname;
    
    if (currentPath.includes('login.html')) {
        initLoginPage();
    } else if (currentPath.includes('index.html') || currentPath === '/') {
        initMainPage();
    }
    
    // 绑定对话框关闭按钮
    const closeBtn = document.querySelector('.dialog-overlay .close-btn');
    if (closeBtn) {
        closeBtn.addEventListener('click', function() {
            const dialog = document.getElementById('editDialog');
            dialog.style.display = 'none';
            
            const dialogBox = dialog.querySelector('.dialog-box');
            if (dialogBox) {
                dialogBox.style.width = '';
                dialogBox.style.maxWidth = '';
            }
        });
    }
});

// 加载通道数据
async function loadChannelsData() {
    console.log('Loading channels data...');
    try {
        const result = await API.getChannels();
        console.log('Channels API result:', result);
        
        if (result.success) {
            renderChannelsTable(result.data);
            console.log('Channels rendered successfully');
        } else {
            console.error('加载通道数据失败:', result.message);
        }
    } catch (error) {
        console.error('Load channels error:', error);
    }
}

// 渲染通道表格
function renderChannelsTable(channels) {
    const tbody = document.getElementById('channelsTableBody');
    tbody.innerHTML = '';
    
    channels.forEach(channel => {
        const row = document.createElement('tr');
        row.innerHTML = `
            <td>${channel.channel_no}</td>
            <td>${channel.channel_name}</td>
            <td>${channel.channel_type}</td>
            <td>${channel.source_ip}:${channel.source_port}</td>
            <td>${channel.dest_ip}:${channel.dest_port}</td>
            <td class="status-online">在线</td>
            <td>
                <button class="btn-small btn-primary btn-edit" onclick="editChannel(${channel.channel_no})">编辑</button>
                <button class="btn-small btn-secondary btn-detail" onclick="viewChannel(${channel.channel_no})">详情</button>
                <button class="btn-small btn-delete" onclick="deleteChannel(${channel.channel_no})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
}

// 导出全局函数
window.loadChannelsData = loadChannelsData;
window.toggleMenuGroup = toggleMenuGroup;