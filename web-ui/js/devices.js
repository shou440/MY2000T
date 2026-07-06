// 设备管理JavaScript

let currentEditingDevice = null;
let allDevices = []; // 保存所有设备数据
let allChannels = []; // 保存所有通道数据

// 加载设备数据
async function loadDevicesData() {
    console.log('Loading devices data...');
    try {
        const [devicesResult, channelsResult] = await Promise.all([
            API.getDevices(),
            API.getChannels()
        ]);
        
        if (devicesResult.success) {
            allDevices = devicesResult.data || [];
            console.log('Devices loaded:', allDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            allDevices = [];
        }
        
        if (channelsResult.success) {
            allChannels = channelsResult.data || [];
            console.log('Channels loaded:', allChannels.length);
            
            // 更新通道过滤下拉框，并获取默认选中的通道号
            const selectedChannel = updateChannelFilter();
            
            // 立即根据选中的通道过滤设备
            filterDevicesByChannel(selectedChannel);
        } else {
            renderDevicesTable(allDevices);
        }
        
    } catch (error) {
        console.error('Load devices error:', error);
    }
}

// 更新通道过滤下拉框
function updateChannelFilter() {
    console.log('=== updateChannelFilter called ===');
    
    const channelFilter = document.getElementById('channelFilter');
    console.log('channelFilter element:', channelFilter);
    
    if (!channelFilter) {
        console.error('channelFilter element not found!');
        return '';
    }
    
    console.log('allChannels length:', allChannels.length);
    console.log('allChannels data:', allChannels);
    
    // 保存当前选中的值
    const currentValue = channelFilter.value;
    console.log('current value:', currentValue);
    
    // 清空现有选项（去掉"全部通道"选项，直接显示系统通道）
    channelFilter.innerHTML = '';
    
    // 添加通道选项
    if (allChannels && allChannels.length > 0) {
        allChannels.forEach((channel, index) => {
            console.log('Adding channel option:', index, channel);
            const option = document.createElement('option');
            option.value = channel.channel_no;
            option.textContent = `通道${channel.channel_no} - ${channel.channel_name}`;
            channelFilter.appendChild(option);
        });
        console.log('Total options added:', channelFilter.options.length);
    } else {
        console.error('No channels data to add!');
    }
    
    // 如果之前有选中值且仍然存在，则恢复选择
    // 否则默认选中第一个通道
    let selectedValue = '';
    if (currentValue !== '' && currentValue !== undefined) {
        const hasOption = Array.from(channelFilter.options).some(opt => opt.value == currentValue);
        console.log('Has previous option:', hasOption);
        if (hasOption) {
            channelFilter.value = currentValue;
            selectedValue = currentValue;
        } else if (allChannels.length > 0) {
            channelFilter.value = allChannels[0].channel_no;
            selectedValue = allChannels[0].channel_no;
        }
    } else if (allChannels.length > 0) {
        // 默认选中第一个通道
        channelFilter.value = allChannels[0].channel_no;
        selectedValue = allChannels[0].channel_no;
    }
    
    console.log('Final selected value:', selectedValue);
    console.log('Final channelFilter value:', channelFilter.value);
    console.log('=== updateChannelFilter completed ===');
    
    return selectedValue;
}

// 根据通道过滤设备
function filterDevicesByChannel(channelNo) {
    console.log('Filter devices by channel:', channelNo);
    console.log('All devices:', allDevices.length);
    
    let filteredDevices = allDevices;
    
    if (channelNo && channelNo !== '') {
        const channelNum = parseInt(channelNo);
        console.log('Filtering by channel number:', channelNum);
        filteredDevices = allDevices.filter(device => {
            const match = device.channel_no === channelNum;
            console.log('Device', device.device_no, 'channel_no:', device.channel_no, 'match:', match);
            return match;
        });
    }
    
    console.log('Filtered devices:', filteredDevices.length);
    renderDevicesTable(filteredDevices);
}

// 渲染设备表格
function renderDevicesTable(devices) {
    const tbody = document.getElementById('devicesTableBody');
    tbody.innerHTML = '';
    
    if (!devices || devices.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" style="text-align: center; padding: 20px; color: #666;">暂无设备数据</td></tr>';
        return;
    }
    
    devices.forEach(device => {
        const row = document.createElement('tr');
        
        // 查找对应的通道名称
        const channel = allChannels.find(c => c.channel_no === device.channel_no);
        const channelName = channel ? channel.channel_name : `通道${device.channel_no}`;
        
        row.innerHTML = `
            <td>${device.device_no}</td>
            <td>${device.device_name}</td>
            <td>${channelName}</td>
            <td>${device.protocal || '-'}</td>
            <td>${device.device_addr || '-'}</td>
            <td class="status-online">在线</td>
            <td>
                <button class="btn-small btn-primary btn-edit" onclick="editDevice(${device.device_no})">编辑</button>
                <button class="btn-small btn-secondary btn-detail" onclick="viewDevice(${device.device_no})">详情</button>
                <button class="btn-small btn-delete" onclick="deleteDevice(${device.device_no})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
}

// 编辑设备
async function editDevice(deviceNo) {
    console.log('Edit device:', deviceNo);
    
    try {
        const device = allDevices.find(d => d.device_no === deviceNo);
        if (!device) {
            alert('设备不存在');
            return;
        }
        
        currentEditingDevice = device;
        
        // 显示编辑对话框
        showDeviceDialog('编辑设备', device);
    } catch (error) {
        console.error('Edit device error:', error);
        alert('编辑设备失败');
    }
}

// 查看设备详情
async function viewDevice(deviceNo) {
    console.log('View device:', deviceNo);
    
    try {
        const device = allDevices.find(d => d.device_no === deviceNo);
        if (!device) {
            alert('设备不存在');
            return;
        }
        
        // 显示详情对话框
        showDeviceDetailDialog('设备详情', device);
    } catch (error) {
        console.error('View device error:', error);
        alert('查看设备详情失败');
    }
}

// 删除设备
async function deleteDevice(deviceNo) {
    console.log('Delete device:', deviceNo);
    
    if (!confirm(`确定要删除设备 ${deviceNo} 吗？此操作不可恢复！`)) {
        return;
    }
    
    try {
        const result = await API.deleteDevice(deviceNo);
        
        if (result.success) {
            alert('设备删除成功');
            // 重新加载设备列表
            loadDevicesData();
        } else {
            alert('设备删除失败: ' + result.message);
        }
    } catch (error) {
        console.error('Delete device error:', error);
        alert('删除设备失败');
    }
}

// 添加新设备
function addDevice() {
    console.log('Add new device');
    currentEditingDevice = null;
    
    // 获取当前选择的通道
    const selectedChannel = document.getElementById('channelFilter')?.value;
    
    // 计算最大设备号加1
    let newDeviceNo = 1;
    if (allDevices && allDevices.length > 0) {
        const maxDeviceNo = Math.max(...allDevices.map(d => d.device_no));
        newDeviceNo = maxDeviceNo + 1;
    }
    console.log('New device number:', newDeviceNo);
    
    // 显示添加对话框（带预填的通道号和设备号）
    showDeviceDialog('添加设备', null, selectedChannel, newDeviceNo);
}

// 显示设备编辑/添加对话框
function showDeviceDialog(title, deviceData, prefillChannelNo = null, prefillDeviceNo = null) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    // 确定设备号的值
    let deviceNoValue = '';
    if (deviceData) {
        deviceNoValue = deviceData.device_no;
    } else if (prefillDeviceNo) {
        deviceNoValue = prefillDeviceNo;
    }
    
    // 生成表单HTML
    const formHtml = `
        <div class="form-row">
            <div class="form-field">
                <label>设备号 *</label>
                <input type="number" id="editDeviceNo" value="${deviceNoValue}" ${deviceData ? 'readonly' : ''} required>
            </div>
            <div class="form-field">
                <label>所属通道 *</label>
                <select id="editDeviceChannel" required>
                    ${allChannels.map(channel => `
                        <option value="${channel.channel_no}" 
                            ${(deviceData && deviceData.channel_no === channel.channel_no) || 
                              (!deviceData && prefillChannelNo == channel.channel_no) ? 'selected' : ''}>
                            通道${channel.channel_no} - ${channel.channel_name}
                        </option>
                    `).join('')}
                </select>
            </div>
        </div>
        
        <div class="form-field">
            <label>设备名称 *</label>
            <input type="text" id="editDeviceName" value="${deviceData ? deviceData.device_name : ''}" required>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>设备类型</label>
                <input type="number" id="editDeviceType" value="${deviceData ? deviceData.device_type : 0}">
            </div>
            <div class="form-field">
                <label>设备地址</label>
                <input type="number" id="editDeviceAddr" value="${deviceData ? deviceData.device_addr : 1}">
            </div>
        </div>
        
        <div class="form-field">
                <label>通讯规约</label>
                <select id="editProtocal">
                    <option value="iec104" ${deviceData && deviceData.protocal === 'iec104' ? 'selected' : ''}>IEC104从站</option>
                    <option value="iec104slave" ${deviceData && deviceData.protocal === 'iec104slave' ? 'selected' : ''}>IEC104从站(兼容)</option>
                    <option value="modbus" ${deviceData && deviceData.protocal === 'modbus' ? 'selected' : ''}>Modbus</option>
                    <option value="mqttslave" ${deviceData && deviceData.protocal === 'mqttslave' ? 'selected' : ''}>MQTT Slave</option>
                    <option value="mqtttrans" ${deviceData && deviceData.protocal === 'mqtttrans' ? 'selected' : ''}>MQTT转发</option>
                    <option value="bypass" ${deviceData && deviceData.protocal === 'bypass' ? 'selected' : ''}>旁路</option>
                    <option value="modbustrans" ${deviceData && deviceData.protocal === 'modbustrans' ? 'selected' : ''}>Modbus转发</option>
                    <option value="iec104master" ${deviceData && deviceData.protocal === 'iec104master' ? 'selected' : ''}>IEC104主站</option>
                </select>
            </div>
        
        <div class="form-field">
            <label>Lua脚本文件</label>
            <input type="text" id="editLuaFile" value="${deviceData ? deviceData.lua_file : ''}" placeholder="例如: my120.lua">
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>采集器号</label>
                <input type="number" id="editGatherNo" value="${deviceData ? deviceData.gather_no : 1}">
            </div>
            <div class="form-field">
                <label>是否有效</label>
                <select id="editDeviceIsValid">
                    <option value="1" ${deviceData && deviceData.is_valid === 1 ? 'selected' : ''}>有效</option>
                    <option value="0" ${deviceData && deviceData.is_valid === 0 ? 'selected' : ''}>无效</option>
                </select>
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>源IP地址</label>
                <input type="text" id="editDeviceSourceIp" value="${deviceData ? deviceData.source_ip : '127.0.0.1'}">
            </div>
            <div class="form-field">
                <label>源端口</label>
                <input type="number" id="editDeviceSourcePort" value="${deviceData ? deviceData.source_port : ''}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>目的IP地址</label>
                <input type="text" id="editDeviceDestIp" value="${deviceData ? deviceData.dest_ip : '127.0.0.1'}">
            </div>
            <div class="form-field">
                <label>目的端口</label>
                <input type="number" id="editDeviceDestPort" value="${deviceData ? deviceData.dest_port : ''}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>串口</label>
                <input type="text" id="editDeviceComPort" value="${deviceData ? deviceData.com_port : 'ttyS1'}">
            </div>
            <div class="form-field">
                <label>波特率</label>
                <input type="number" id="editDeviceBaud" value="${deviceData ? deviceData.port_baud : 9600}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>校验位</label>
                <select id="editDeviceComParity">
                    <option value="0" ${deviceData && deviceData.com_parity === 0 ? 'selected' : ''}>无校验</option>
                    <option value="1" ${deviceData && deviceData.com_parity === 1 ? 'selected' : ''}>奇校验</option>
                    <option value="2" ${deviceData && deviceData.com_parity === 2 ? 'selected' : ''}>偶校验</option>
                </select>
            </div>
            <div class="form-field">
                <label>数据位</label>
                <input type="number" id="editDeviceStartBits" value="${deviceData ? deviceData.start_bits : 8}">
            </div>
            <div class="form-field">
                <label>停止位</label>
                <input type="number" id="editDeviceStopBits" value="${deviceData ? deviceData.stop_bits : 1}">
            </div>
            <div class="form-field">
                <label>通讯标识</label>
                <input type="text" id="editDeviceComParam" value="${deviceData ? deviceData.com_param : ''}">
            </div>
        </div>
        
        <div class="form-row">
            <div class="form-field">
                <label>超时时间(ms)</label>
                <input type="number" id="editDeviceTimeout" value="${deviceData ? deviceData.time_out : 6000}">
            </div>
            <div class="form-field">
                <label>检查间隔(ms)</label>
                <input type="number" id="editDeviceCheckGap" value="${deviceData ? deviceData.check_gap : 10000}">
            </div>
        </div>
    `;
    
    dialogBody.innerHTML = formHtml;
    dialog.style.display = 'flex';
    
    // 绑定保存和取消按钮事件
    document.getElementById('saveBtn').onclick = saveDevice;
    document.getElementById('cancelBtn').onclick = closeDeviceDialog;
    
    // ESC键关闭对话框
    document.addEventListener('keydown', function(e) {
        if (e.key === 'Escape') {
            closeDeviceDialog();
        }
    });
}

// 显示设备详情对话框
function showDeviceDetailDialog(title, deviceData) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    // 查找通道名称
    const channel = allChannels.find(c => c.channel_no === deviceData.channel_no);
    const channelName = channel ? `${channel.channel_name} (通道${channel.channel_no})` : `通道${deviceData.channel_no}`;
    
    const detailHtml = `
        <div class="detail-info">
            <p><strong>设备号:</strong> ${deviceData.device_no}</p>
            <p><strong>设备名称:</strong> ${deviceData.device_name}</p>
            <p><strong>所属通道:</strong> ${channelName}</p>
            <p><strong>设备类型:</strong> ${deviceData.device_type}</p>
            <p><strong>设备地址:</strong> ${deviceData.device_addr}</p>
            <p><strong>通讯规约:</strong> ${deviceData.protocal || '-'}</p>
            <p><strong>Lua脚本:</strong> ${deviceData.lua_file || '未设置'}</p>
            <p><strong>采集器号:</strong> ${deviceData.gather_no}</p>
            <p><strong>是否有效:</strong> ${deviceData.is_valid === 1 ? '有效' : '无效'}</p>
            <p><strong>源地址:</strong> ${deviceData.source_ip}:${deviceData.source_port}</p>
            <p><strong>目的地址:</strong> ${deviceData.dest_ip}:${deviceData.dest_port}</p>
            <p><strong>串口:</strong> ${deviceData.com_port}</p>
            <p><strong>波特率:</strong> ${deviceData.port_baud}</p>
            <p><strong>超时时间:</strong> ${deviceData.time_out}ms</p>
            <p><strong>检查间隔:</strong> ${deviceData.check_gap}ms</p>
        </div>
    `;
    
    dialogBody.innerHTML = detailHtml;
    dialog.style.display = 'flex';
    
    // 只显示取消按钮
    document.getElementById('saveBtn').style.display = 'none';
    document.getElementById('cancelBtn').onclick = function() {
        closeDeviceDialog();
        document.getElementById('saveBtn').style.display = 'block';
    };
}

// 关闭设备对话框
function closeDeviceDialog() {
    const dialog = document.getElementById('editDialog');
    dialog.style.display = 'none';
    currentEditingDevice = null;
}

// 保存设备数据
async function saveDevice() {
    console.log('Save device');
    
    // 获取表单数据
    const deviceData = {
        device_no: parseInt(document.getElementById('editDeviceNo').value),
        device_name: document.getElementById('editDeviceName').value,
        channel_no: parseInt(document.getElementById('editDeviceChannel').value),
        device_type: parseInt(document.getElementById('editDeviceType').value),
        device_addr: parseInt(document.getElementById('editDeviceAddr').value),
        protocal: document.getElementById('editProtocal').value,
        lua_file: document.getElementById('editLuaFile').value,
        gather_no: parseInt(document.getElementById('editGatherNo').value),
        is_valid: parseInt(document.getElementById('editDeviceIsValid').value),
        source_ip: document.getElementById('editDeviceSourceIp').value,
        source_port: parseInt(document.getElementById('editDeviceSourcePort').value),
        dest_ip: document.getElementById('editDeviceDestIp').value,
        dest_port: parseInt(document.getElementById('editDeviceDestPort').value),
        com_port: document.getElementById('editDeviceComPort').value,
        port_baud: parseInt(document.getElementById('editDeviceBaud').value),
        com_parity: parseInt(document.getElementById('editDeviceComParity').value),
        start_bits: parseInt(document.getElementById('editDeviceStartBits').value),
        stop_bits: parseInt(document.getElementById('editDeviceStopBits').value),
        com_param: document.getElementById('editDeviceComParam').value,
        time_out: parseInt(document.getElementById('editDeviceTimeout').value),
        check_gap: parseInt(document.getElementById('editDeviceCheckGap').value)
    };
    
    // 验证必填字段
    if (!deviceData.device_name || !deviceData.channel_no) {
        alert('请填写必填字段');
        return;
    }
    
    try {
        let result;
        if (currentEditingDevice) {
            // 更新现有设备
            result = await API.updateDevice(deviceData.device_no, deviceData);
        } else {
            // 创建新设备
            result = await API.createDevice(deviceData);
        }
        
        if (result.success) {
            alert(currentEditingDevice ? '设备更新成功' : '设备创建成功');
            closeDeviceDialog();
            // 重新加载设备列表
            loadDevicesData();
        } else {
            alert('保存失败: ' + result.message);
        }
    } catch (error) {
        console.error('Save device error:', error);
        alert('保存设备失败');
    }
}

// 绑定事件监听器
document.addEventListener('DOMContentLoaded', function() {
    // 添加设备按钮
    const addDeviceBtn = document.getElementById('addDeviceBtn');
    if (addDeviceBtn) {
        addDeviceBtn.addEventListener('click', addDevice);
    }
    
    // 通道过滤下拉框
    const channelFilter = document.getElementById('channelFilter');
    if (channelFilter) {
        channelFilter.addEventListener('change', function() {
            const selectedChannel = this.value;
            filterDevicesByChannel(selectedChannel);
        });
    }
});

// 导出全局函数
window.editDevice = editDevice;
window.viewDevice = viewDevice;
window.deleteDevice = deleteDevice;
window.addDevice = addDevice;
window.loadDevicesData = loadDevicesData;
window.filterDevicesByChannel = filterDevicesByChannel;