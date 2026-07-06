// 通道管理JavaScript

let currentEditingChannel = null;

// 编辑通道
async function editChannel(channelNo) {
    console.log('Edit channel:', channelNo);
    
    try {
        // 获取所有通道数据
        const result = await API.getChannels();
        if (!result.success) {
            alert('获取通道数据失败');
            return;
        }
        
        // 找到要编辑的通道
        const channel = result.data.find(c => c.channel_no === channelNo);
        if (!channel) {
            alert('通道不存在');
            return;
        }
        
        currentEditingChannel = channel;
        
        // 显示编辑对话框
        showDialog('编辑通道', channel);
    } catch (error) {
        console.error('Edit channel error:', error);
        alert('编辑通道失败');
    }
}

// 查看通道详情
async function viewChannel(channelNo) {
    console.log('View channel:', channelNo);
    
    try {
        const result = await API.getChannels();
        if (!result.success) {
            alert('获取通道数据失败');
            return;
        }
        
        const channel = result.data.find(c => c.channel_no === channelNo);
        if (!channel) {
            alert('通道不存在');
            return;
        }
        
        // 显示详情对话框
        showDetailDialog('通道详情', channel);
    } catch (error) {
        console.error('View channel error:', error);
        alert('查看通道详情失败');
    }
}

// 删除通道
async function deleteChannel(channelNo) {
    console.log('Delete channel:', channelNo);
    
    if (!confirm(`确定要删除通道 ${channelNo} 吗？此操作不可恢复！`)) {
        return;
    }
    
    try {
        const result = await API.deleteChannel(channelNo);
        
        if (result.success) {
            alert('通道删除成功');
            // 重新加载通道列表
            loadChannelsData();
        } else {
            alert('通道删除失败: ' + result.message);
        }
    } catch (error) {
        console.error('Delete channel error:', error);
        alert('删除通道失败');
    }
}

// 添加新通道
function addChannel() {
    console.log('Add new channel');
    currentEditingChannel = null;
    
    // 显示添加对话框（空表单）
    showDialog('添加通道', null);
}

// 显示编辑/添加对话框
function showDialog(title, channelData) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    // 生成表单HTML
    const formHtml = `
        <div class="form-row">
            <div class="form-field">
                <label>通道号 *</label>
                <input type="number" id="editChannelNo" value="${channelData ? channelData.channel_no : ''}" ${channelData ? 'readonly' : ''} required>
            </div>
            <div class="form-field">
                <label>通道类型 *</label>
                <select id="editChannelType" required>
                    <option value="mqtt" ${channelData && channelData.channel_type === 'mqtt' ? 'selected' : ''}>MQTT</option>
                    <option value="TCPServer" ${channelData && channelData.channel_type === 'TCPServer' ? 'selected' : ''}>TCP服务端</option>
                    <option value="TCPClient" ${channelData && channelData.channel_type === 'TCPClient' ? 'selected' : ''}>TCP客户端</option>
                    <option value="Serial" ${channelData && channelData.channel_type === 'Serial' ? 'selected' : ''}>串口</option>
                </select>
            </div>
        </div>
        
        <div class="form-field">
            <label>通道名称 *</label>
            <input type="text" id="editChannelName" value="${channelData ? channelData.channel_name : ''}" required>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>源IP地址</label>
                <input type="text" id="editSourceIp" value="${channelData ? channelData.source_ip : '127.0.0.1'}">
            </div>
            <div class="form-field">
                <label>源端口</label>
                <input type="number" id="editSourcePort" value="${channelData ? channelData.source_port : ''}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>目的IP地址</label>
                <input type="text" id="editDestIp" value="${channelData ? channelData.dest_ip : '127.0.0.1'}">
            </div>
            <div class="form-field">
                <label>目的端口</label>
                <input type="number" id="editDestPort" value="${channelData ? channelData.dest_port : ''}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>串口</label>
                <input type="text" id="editComPort" value="${channelData ? channelData.com_port : 'ttyS1'}">
            </div>
            <div class="form-field">
                <label>波特率</label>
                <input type="number" id="editPortBaud" value="${channelData ? channelData.port_baud : 9600}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>校验位</label>
                <select id="editComParity">
                    <option value="0" ${channelData && channelData.com_parity === 0 ? 'selected' : ''}>无校验</option>
                    <option value="1" ${channelData && channelData.com_parity === 1 ? 'selected' : ''}>奇校验</option>
                    <option value="2" ${channelData && channelData.com_parity === 2 ? 'selected' : ''}>偶校验</option>
                </select>
            </div>
            <div class="form-field">
                <label>数据位</label>
                <input type="number" id="editStartBits" value="${channelData ? channelData.start_bits : 8}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>停止位</label>
                <input type="number" id="editStopBits" value="${channelData ? channelData.stop_bits : 1}">
            </div>
            <div class="form-field">
                <label>超时时间(ms)</label>
                <input type="number" id="editTimeOut" value="${channelData ? channelData.time_out : 6000}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>检查间隔(ms)</label>
                <input type="number" id="editCheckGap" value="${channelData ? channelData.check_gap : 10000}">
            </div>
            <div class="form-field">
                <label>是否有效</label>
                <select id="editIsValid">
                    <option value="1" ${channelData && channelData.is_valid === 1 ? 'selected' : ''}>有效</option>
                    <option value="0" ${channelData && channelData.is_valid === 0 ? 'selected' : ''}>无效</option>
                </select>
            </div>
        </div>
        
        <div class="form-field">
            <label>通讯标识</label>
            <input type="text" id="editComParam" value="${channelData ? channelData.com_param : ''}">
        </div>
    `;
    
    dialogBody.innerHTML = formHtml;
    dialog.style.display = 'flex';
    
    // 绑定保存和取消按钮事件
    document.getElementById('saveBtn').onclick = saveChannel;
    document.getElementById('cancelBtn').onclick = closeDialog;
    
    // ESC键关闭对话框
    document.addEventListener('keydown', function(e) {
        if (e.key === 'Escape') {
            closeDialog();
        }
    });
}

// 显示详情对话框
function showDetailDialog(title, channelData) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    const detailHtml = `
        <div class="detail-info">
            <p><strong>通道号:</strong> ${channelData.channel_no}</p>
            <p><strong>通道名称:</strong> ${channelData.channel_name}</p>
            <p><strong>通道类型:</strong> ${channelData.channel_type}</p>
            <p><strong>源地址:</strong> ${channelData.source_ip}:${channelData.source_port}</p>
            <p><strong>目的地址:</strong> ${channelData.dest_ip}:${channelData.dest_port}</p>
            <p><strong>串口:</strong> ${channelData.com_port}</p>
            <p><strong>波特率:</strong> ${channelData.port_baud}</p>
            <p><strong>校验位:</strong> ${channelData.com_parity === 0 ? '无校验' : channelData.com_parity === 1 ? '奇校验' : '偶校验'}</p>
            <p><strong>数据位:</strong> ${channelData.start_bits}</p>
            <p><strong>停止位:</strong> ${channelData.stop_bits}</p>
            <p><strong>超时时间:</strong> ${channelData.time_out}ms</p>
            <p><strong>检查间隔:</strong> ${channelData.check_gap}ms</p>
            <p><strong>是否有效:</strong> ${channelData.is_valid === 1 ? '有效' : '无效'}</p>
            <p><strong>备注:</strong> ${channelData.com_param || '无'}</p>
        </div>
    `;
    
    dialogBody.innerHTML = detailHtml;
    dialog.style.display = 'flex';
    
    // 只显示取消按钮
    document.getElementById('saveBtn').style.display = 'none';
    document.getElementById('cancelBtn').onclick = function() {
        closeDialog();
        document.getElementById('saveBtn').style.display = 'block';
    };
}

// 关闭对话框
function closeDialog() {
    const dialog = document.getElementById('editDialog');
    dialog.style.display = 'none';
    currentEditingChannel = null;
}

// 保存通道数据
async function saveChannel() {
    console.log('Save channel');
    
    // 获取表单数据
    const channelData = {
        channel_no: parseInt(document.getElementById('editChannelNo').value),
        channel_type: document.getElementById('editChannelType').value,
        channel_name: document.getElementById('editChannelName').value,
        source_ip: document.getElementById('editSourceIp').value,
        source_port: parseInt(document.getElementById('editSourcePort').value),
        dest_ip: document.getElementById('editDestIp').value,
        dest_port: parseInt(document.getElementById('editDestPort').value),
        com_port: document.getElementById('editComPort').value,
        port_baud: parseInt(document.getElementById('editPortBaud').value),
        com_parity: parseInt(document.getElementById('editComParity').value),
        start_bits: parseInt(document.getElementById('editStartBits').value),
        stop_bits: parseInt(document.getElementById('editStopBits').value),
        com_param: document.getElementById('editComParam').value,
        time_out: parseInt(document.getElementById('editTimeOut').value),
        check_gap: parseInt(document.getElementById('editCheckGap').value),
        is_valid: parseInt(document.getElementById('editIsValid').value)
    };
    
    // 验证必填字段
    if (!channelData.channel_name || !channelData.channel_type) {
        alert('请填写必填字段');
        return;
    }
    
    try {
        let result;
        if (currentEditingChannel) {
            // 更新现有通道
            result = await API.updateChannel(channelData.channel_no, channelData);
        } else {
            // 创建新通道
            result = await API.createChannel(channelData);
        }
        
        if (result.success) {
            alert(currentEditingChannel ? '通道更新成功' : '通道创建成功');
            closeDialog();
            // 重新加载通道列表
            loadChannelsData();
        } else {
            alert('保存失败: ' + result.message);
        }
    } catch (error) {
        console.error('Save channel error:', error);
        alert('保存通道失败');
    }
}

// 绑定添加按钮事件
document.addEventListener('DOMContentLoaded', function() {
    const addChannelBtn = document.getElementById('addChannelBtn');
    if (addChannelBtn) {
        addChannelBtn.addEventListener('click', addChannel);
    }
});

// 导出全局函数
window.editChannel = editChannel;
window.viewChannel = viewChannel;
window.deleteChannel = deleteChannel;
window.addChannel = addChannel;