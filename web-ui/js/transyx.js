// 遥信转发管理JavaScript
console.log('transyx.js loaded successfully - v5.2');

let currentEditingTransyx = null;
let transyxAllTransyx = [];
let transyxAllChannels = [];
let transyxAllDevices = [];
let transyxAllYX = [];
let selectedTransyxDeviceNo = null;
let transyxExpandedChannels = {};
let transyxClipboard = [];

// 对话框相关变量
let dialogSelectedDeviceNo = null;
let dialogExpandedChannels = {};

// WebSocket连接变量
let transyxWebSocket = null;
let transyxWebSocketReconnectTimer = null;
let transyxWebSocketReconnectDelay = 3000;
let transyxWebSocketManualClose = false;

function connectTransyxWebSocket() {
    if (transyxWebSocket) {
        transyxWebSocket.close();
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    transyxWebSocket = new WebSocket(wsUrl);

    transyxWebSocket.onopen = function() {
        console.log('Transyx WebSocket connection established');
        transyxWebSocketReconnectDelay = 3000;
    };

    transyxWebSocket.onmessage = function(event) {
        if (event.data instanceof Blob) {
            const reader = new FileReader();
            reader.onload = function() {
                const buffer = new Uint8Array(reader.result);
                if (buffer.length >= 2 && buffer[0] === 0x54 && buffer[1] === 0x59) {
                    handleTransYXBinaryData(buffer);
                } else if (buffer.length >= 1 && buffer[0] === 0x59) {
                    handleTransyxYXBinaryData(buffer);
                }
            };
            reader.readAsArrayBuffer(event.data);
        } else {
            try {
                const data = JSON.parse(event.data);
                if (data.type === 'transyx') {
                    handleTransyxRealtimeData(data);
                }
            } catch (e) {
            }
        }
    };

    transyxWebSocket.onclose = function(event) {
        console.log('Transyx WebSocket connection closed, code:', event.code, 'reason:', event.reason);
        if (!transyxWebSocketManualClose) {
            scheduleTransyxReconnect();
        }
    };

    transyxWebSocket.onerror = function(error) {
        console.error('Transyx WebSocket error:', error);
        if (!transyxWebSocketManualClose) {
            scheduleTransyxReconnect();
        }
    };
}

function scheduleTransyxReconnect() {
    if (transyxWebSocketReconnectTimer) {
        clearTimeout(transyxWebSocketReconnectTimer);
    }
    console.log('Transyx WebSocket reconnecting in', transyxWebSocketReconnectDelay, 'ms');
    transyxWebSocketReconnectTimer = setTimeout(function() {
        connectTransyxWebSocket();
        transyxWebSocketReconnectDelay = Math.min(transyxWebSocketReconnectDelay * 2, 30000);
    }, transyxWebSocketReconnectDelay);
}

function closeTransyxWebSocket() {
    transyxWebSocketManualClose = true;
    if (transyxWebSocketReconnectTimer) {
        clearTimeout(transyxWebSocketReconnectTimer);
    }
    if (transyxWebSocket) {
        transyxWebSocket.close();
    }
}

// 处理实时转发遥信数据
function handleTransyxRealtimeData(data) {
    console.log('Received transyx realtime data:', data);
    
    const gatewayNo = data.gateway_no;
    const transNo = data.trans_no;
    const yxValue = data.yx_value;
    
    // 更新本地缓存中的转发遥信数据
    const transyxIndex = transyxAllTransyx.findIndex(t => 
        t.gateway_no === gatewayNo && t.trans_no === transNo
    );
    
    if (transyxIndex !== -1) {
        transyxAllTransyx[transyxIndex].yx_value = yxValue;
        transyxAllTransyx[transyxIndex].value_valid = true;
        
        // 同步更新window对象
        window.transyxAllTransyx = transyxAllTransyx;
        
        // 如果当前选中的设备是这个转发设备，刷新表格显示
        if (selectedTransyxDeviceNo === gatewayNo) {
            updateTransyxTableRow(transyxIndex);
        }
    }
}

// 处理转发遥信二进制帧数据
function handleTransYXBinaryData(buffer) {
    if (buffer.length < 10 || buffer[0] !== 0x54 || buffer[1] !== 0x59) {
        return;
    }
    
    if (!transyxAllTransyx || transyxAllTransyx.length === 0) {
        return;
    }
    
    const gatewayNo = (buffer[2] << 8) | buffer[3];
    const transNo = (buffer[4] << 8) | buffer[5];
    const yxValue = buffer[6];
    const needUpload = buffer[7] === 1;
    const valueValid = buffer[8] === 1;
    
    const transyxIndex = transyxAllTransyx.findIndex(t => 
        t.gateway_no === gatewayNo && t.trans_no === transNo
    );
    
    if (transyxIndex !== -1) {
        transyxAllTransyx[transyxIndex].yx_value = yxValue;
        transyxAllTransyx[transyxIndex].need_upload = needUpload;
        transyxAllTransyx[transyxIndex].value_valid = valueValid;
        
        window.transyxAllTransyx = transyxAllTransyx;
        
        if (selectedTransyxDeviceNo === gatewayNo) {
            updateTransyxTableRow(transyxIndex);
        }
    }
}

// 处理二进制遥信数据（更新转发遥信表格中的源遥信当前值）
function handleTransyxYXBinaryData(buffer) {
    if (buffer.length < 6 || buffer[0] !== 0x59) {
        return;
    }
    
    if (!transyxAllTransyx || transyxAllTransyx.length === 0) {
        return;
    }
    
    const deviceNo = (buffer[1] << 8) | buffer[2];
    const yxNo = (buffer[3] << 8) | buffer[4];
    const value = buffer[5];
    
    transyxAllTransyx.forEach((transyx, index) => {
        if (transyx.device_no === deviceNo && transyx.yx_no === yxNo) {
            transyx.yx_value = transyx.is_reserve ? (value == 0 ? 1 : 0) : value;
            transyx.value_valid = true;
            
            window.transyxAllTransyx = transyxAllTransyx;
            
            if (selectedTransyxDeviceNo === transyx.gateway_no) {
                updateTransyxTableRow(index);
            }
        }
    });
}

// 更新表格中的单行显示
function updateTransyxTableRow(index) {
    const tbody = document.getElementById('transyxTableBody');
    if (!tbody) return;
    
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
    const localIndex = deviceTransyx.findIndex(t => t === transyxAllTransyx[index]);
    
    if (localIndex !== -1) {
        const transyx = deviceTransyx[localIndex];
        const row = tbody.children[localIndex];
        
        if (row) {
            // 更新遥信值列（第8列，索引7），考虑is_reserve取反
            const displayValue = transyx.is_reserve && transyx.yx_value !== undefined 
                ? (transyx.yx_value === 0 ? 1 : 0) 
                : (transyx.yx_value !== undefined ? transyx.yx_value : '-');
            
            const valueCell = row.children[7];
            if (valueCell) {
                valueCell.textContent = displayValue;
                // 添加闪烁效果
                valueCell.style.backgroundColor = '#ffffcc';
                setTimeout(() => {
                    valueCell.style.backgroundColor = '';
                }, 500);
            }
            
            // 更新值有效列（第10列，索引9）
            const validCell = row.children[9];
            if (validCell) {
                validCell.textContent = transyx.value_valid ? '是' : '否';
            }
        }
    }
}

async function loadTransyxData() {
    console.log('loadTransyxData called - v5.2');
    try {
        const transyxResult = await API.getTransYX();
        console.log('Transyx result:', transyxResult);
        
        const [channelsResult, devicesResult, yxResult] = await Promise.all([
            API.getChannels(),
            API.getDevices(),
            API.getYX()
        ]);
        
        if (transyxResult.success) {
            transyxAllTransyx = transyxResult.data || [];
            console.log('Transyx loaded:', transyxAllTransyx.length);
            console.log('Transyx data sample:', transyxAllTransyx.slice(0, 3));
        } else {
            console.error('加载遥信转发数据失败:', transyxResult.message);
            transyxAllTransyx = [];
        }
        
        if (channelsResult.success) {
            transyxAllChannels = channelsResult.data || [];
            console.log('Transyx Channels loaded:', transyxAllChannels.length);
        } else {
            console.error('加载通道数据失败:', channelsResult.message);
            transyxAllChannels = [];
        }
        
        if (devicesResult.success) {
            transyxAllDevices = devicesResult.data || [];
            console.log('Transyx Devices loaded:', transyxAllDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            transyxAllDevices = [];
        }
        
        if (yxResult.success) {
            transyxAllYX = yxResult.data || [];
            console.log('Transyx YX loaded:', transyxAllYX.length);
        } else {
            console.error('加载遥信数据失败:', yxResult.message);
            transyxAllYX = [];
        }
        
        window.transyxAllTransyx = transyxAllTransyx;
        window.transyxAllChannels = transyxAllChannels;
        window.transyxAllDevices = transyxAllDevices;
        window.transyxAllYX = transyxAllYX;
        
        renderTransyxDeviceTree();
        
    } catch (error) {
        console.error('Load Transyx error:', error);
    }
}

function renderTransyxDeviceTree() {
    console.log('renderTransyxDeviceTree called');
    const treeContainer = document.getElementById('transyxDeviceTree');
    
    if (!treeContainer) {
        console.error('transyxDeviceTree element NOT FOUND');
        return;
    }
    
    if (!transyxAllChannels || transyxAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    transyxAllChannels.forEach(channel => {
        const channelDevices = transyxAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = transyxExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleTransyxChannel(${channel.channel_no})">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}">▶</span>
                    <span class="tree-icon channel-icon">[C]</span>
                    <span class="tree-label" title="通道${channel.channel_no} - ${channel.channel_name}">
                        通道${channel.channel_no} - ${channel.channel_name}
                    </span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="transyxDeviceList-${channel.channel_no}">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = selectedTransyxDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectTransyxDevice(${device.device_no})" 
                         id="transyxDeviceItem-${device.device_no}">
                        <span class="tree-icon device-icon">[D]</span>
                        <span class="tree-label" title="${device.device_name}">${device.device_name}</span>
                    </div>
                `;
            });
        } else {
            treeHtml += `
                <div style="padding: 6px 10px 6px 26px; color: #999; font-size: 12px;">
                    暂无设备
                </div>
            `;
        }
        
        treeHtml += `
                </div>
            </div>
        `;
    });
    
    treeContainer.innerHTML = treeHtml;
    console.log('Transyx Device tree rendered');
}

function toggleTransyxChannel(channelNo) {
    transyxExpandedChannels[channelNo] = transyxExpandedChannels[channelNo] === false ? true : false;
    
    const deviceList = document.getElementById(`transyxDeviceList-${channelNo}`);
    const toggleIcon = document.querySelector(`#transyxDeviceList-${channelNo}`).previousElementSibling.querySelector('.tree-toggle');
    
    if (transyxExpandedChannels[channelNo]) {
        deviceList.classList.add('expanded');
        toggleIcon.classList.add('expanded');
    } else {
        deviceList.classList.remove('expanded');
        toggleIcon.classList.remove('expanded');
    }
}

function selectTransyxDevice(deviceNo) {
    console.log('Select Transyx device:', deviceNo);
    selectedTransyxDeviceNo = deviceNo;
    
    document.querySelectorAll('#transyxDeviceTree .tree-device-item').forEach(item => {
        item.classList.remove('selected');
    });
    
    const selectedItem = document.getElementById(`transyxDeviceItem-${deviceNo}`);
    if (selectedItem) {
        selectedItem.classList.add('selected');
    }
    
    const device = transyxAllDevices.find(d => d.device_no === deviceNo);
    const deviceInfo = document.getElementById('selectedTransyxDeviceInfo');
    if (deviceInfo && device) {
        deviceInfo.textContent = `当前设备: ${device.device_name} (设备号: ${device.device_no})`;
    }
    
    loadDeviceTransyx(deviceNo);
}

function loadDeviceTransyx(deviceNo) {
    console.log('Loading Transyx for device:', deviceNo);
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === deviceNo);
    console.log('Device Transyx count:', deviceTransyx.length);
    renderTransyxTable(deviceTransyx);
}

function renderTransyxTable(transyxList) {
    console.log('Rendering Transyx table, count:', transyxList.length);
    const tbody = document.getElementById('transyxTableBody');
    const selectAllCheckbox = document.getElementById('selectAllTransyx');
    
    if (!tbody) {
        console.error('transyxTableBody not found');
        return;
    }
    
    tbody.innerHTML = '';
    
    if (selectAllCheckbox) {
        selectAllCheckbox.checked = false;
    }
    
    if (!transyxList || transyxList.length === 0) {
        tbody.innerHTML = '<tr><td colspan="11" style="text-align: center; padding: 40px; color: #999;">该设备暂无转发遥信数据</td></tr>';
        return;
    }
    
    transyxList.forEach((transyx, index) => {
        const sourceDevice = transyxAllDevices.find(d => d.device_no === transyx.device_no);
        const sourceYX = transyxAllYX.find(yx => yx.device_no === transyx.device_no && yx.yx_no === transyx.yx_no);
        
        const displayValue = transyx.is_reserve && transyx.yx_value !== undefined 
            ? (transyx.yx_value === 0 ? 1 : 0) 
            : (transyx.yx_value !== undefined ? transyx.yx_value : '-');
        
        const row = document.createElement('tr');
        row.innerHTML = `
            <td style="text-align: center;">
                <input type="checkbox" class="transyx-checkbox" data-index="${index}">
            </td>
            <td>${transyx.trans_no}</td>
            <td>${sourceDevice ? sourceDevice.device_name : '-'}</td>
            <td>${transyx.device_no}</td>
            <td>${sourceYX ? sourceYX.yx_name : '-'}</td>
            <td>${transyx.yx_no}</td>
            <td>${transyx.is_reserve ? '是' : '否'}</td>
            <td>${displayValue}</td>
            <td>${transyx.need_upload ? '是' : '否'}</td>
            <td>${transyx.value_valid ? '是' : '否'}</td>
            <td>
                <button class="btn-small btn-primary" onclick="editTransyxByIndex(${index})">编辑</button>
                <button class="btn-small btn-delete" onclick="deleteTransyxByIndex(${index})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
}

function editTransyxByIndex(index) {
    console.log('Edit Transyx by index:', index);
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
    if (index >= 0 && index < deviceTransyx.length) {
        const transyx = deviceTransyx[index];
        currentEditingTransyx = transyx;
        showTransyxDialog('编辑转发', transyx);
    }
}

function deleteTransyxByIndex(index) {
    console.log('Delete Transyx by index:', index);
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
    if (index >= 0 && index < deviceTransyx.length) {
        const transyx = deviceTransyx[index];
        const actualIndex = transyxAllTransyx.findIndex(t => t === transyx);
        
        if (confirm(`确定要删除转发点号 ${transyx.trans_no} 吗？`)) {
            if (actualIndex >= 0) {
                API.deleteTransYX(actualIndex).then(result => {
                    if (result.success) {
                        alert('转发删除成功');
                        loadTransyxData();
                    } else {
                        alert('删除失败: ' + result.message);
                    }
                });
            }
        }
    }
}

function addTransyx() {
    console.log('Add Transyx, selected device:', selectedTransyxDeviceNo);
    if (!selectedTransyxDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    
    currentEditingTransyx = null;
    showTransyxDialog('添加转发');
}

function showTransyxDialog(title, data) {
    console.log('showTransyxDialog called, title:', title, 'data:', data);
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    if (data) {
        console.log('showTransyxDialog: editing mode (data exists)');
        const gatewayNo = data.gateway_no;
        const sourceDeviceNo = data.device_no;
        const sourceDeviceYX = sourceDeviceNo ? transyxAllYX.filter(yx => yx.device_no === sourceDeviceNo) : [];
        
        dialogBody.innerHTML = `
            <div class="form-field">
                <label>转发设备号 *</label>
                <select id="editTransyxGatewayNo" required>
                    ${transyxAllDevices.map(d => `
                        <option value="${d.device_no}" ${gatewayNo === d.device_no ? 'selected' : ''}>
                            ${d.device_name} (${d.device_no})
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>转发点号 *</label>
                <input type="number" id="editTransyxNo" value="${data.trans_no}" readonly required>
            </div>
            <div class="form-field">
                <label>源设备 *</label>
                <select id="editTransyxSourceDevice" onchange="updateSourceYXList()" required>
                    ${transyxAllDevices.map(d => `
                        <option value="${d.device_no}" ${sourceDeviceNo === d.device_no ? 'selected' : ''}>
                            ${d.device_name} (${d.device_no})
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>源遥信号 *</label>
                <select id="editTransyxSourceYXNo" required>
                    ${sourceDeviceYX.map(yx => `
                        <option value="${yx.yx_no}" ${data.yx_no === yx.yx_no ? 'selected' : ''}>
                            ${yx.yx_no} - ${yx.yx_name}
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>是否取反</label>
                <select id="editTransyxIsReserve">
                    <option value="false" ${!data.is_reserve ? 'selected' : ''}>否</option>
                    <option value="true" ${data.is_reserve ? 'selected' : ''}>是</option>
                </select>
            </div>
        `;
        
        dialog.style.display = 'flex';
        
        document.getElementById('saveBtn').style.display = 'block';
        document.getElementById('saveBtn').onclick = saveTransyx;
        document.getElementById('cancelBtn').onclick = closeTransyxDialog;
    } else {
        console.log('showTransyxDialog: adding mode (data is null)');
        dialogBody.innerHTML = `
            <div style="display: flex; flex-direction: column; height: 500px;">
                <div style="display: flex; flex: 1; min-height: 0;">
                    <div style="width: 35%; border-right: 1px solid #e0e0e0; display: flex; flex-direction: column;">
                        <div style="padding: 10px; font-weight: bold; border-bottom: 1px solid #e0e0e0; flex-shrink: 0;">设备列表</div>
                        <div id="dialogDeviceTree" style="flex: 1; overflow-y: auto; padding: 5px; min-height: 0;">
                            加载中...
                        </div>
                    </div>
                    <div style="flex: 1; display: flex; flex-direction: column;">
                        <div style="padding: 10px; font-weight: bold; border-bottom: 1px solid #e0e0e0; display: flex; justify-content: space-between; align-items: center; flex-shrink: 0;">
                            <span>遥信列表</span>
                            <input type="checkbox" id="selectAllDialogYX" onchange="toggleSelectAllDialogYX(this.checked)" style="margin: 0;">全选
                        </div>
                        <div id="dialogYXList" style="flex: 1; overflow-y: auto; padding: 5px; min-height: 0;">
                            <div style="padding: 40px; text-align: center; color: #999;">请从左侧选择设备</div>
                        </div>
                    </div>
                </div>
                <div style="padding: 10px; border-top: 1px solid #e0e0e0; flex-shrink: 0;">
                    <label style="margin-right: 15px;">
                        是否取反：
                        <select id="dialogIsReserve">
                            <option value="false" selected>否</option>
                            <option value="true">是</option>
                        </select>
                    </label>
                </div>
            </div>
        `;
        
        dialog.style.display = 'flex';
        
        const dialogBox = dialog.querySelector('.dialog-box');
        if (dialogBox) {
            dialogBox.style.width = '850px';
            dialogBox.style.maxWidth = '850px';
        }
        
        document.getElementById('saveBtn').style.display = 'block';
        document.getElementById('saveBtn').onclick = saveTransyx;
        document.getElementById('cancelBtn').onclick = closeTransyxDialog;
        
        dialogSelectedDeviceNo = null;
        dialogExpandedChannels = {};
        
        // 立即渲染设备树
        console.log('showTransyxDialog - rendering device tree immediately');
        console.log('showTransyxDialog - transyxAllChannels:', transyxAllChannels);
        console.log('showTransyxDialog - window.transyxAllChannels:', window.transyxAllChannels);
        
        try {
            renderTransyxDialogDeviceTree();
            console.log('showTransyxDialog - renderTransyxDialogDeviceTree completed');
        } catch(e) {
            console.error('showTransyxDialog - renderTransyxDialogDeviceTree error:', e);
        }
        
        // 添加事件委托
        setTimeout(() => {
            const treeContainer = document.getElementById('dialogDeviceTree');
            if (treeContainer) {
                console.log('showTransyxDialog - adding event listener to dialogDeviceTree');
                treeContainer.addEventListener('click', handleTransyxDialogTreeClick);
            } else {
                console.error('showTransyxDialog - dialogDeviceTree not found for event binding');
            }
        }, 100);
    }
}

function renderTransyxDialogDeviceTree() {
    console.warn('=== renderTransyxDialogDeviceTree called ===');
    
    const treeContainer = document.getElementById('dialogDeviceTree');
    console.warn('treeContainer:', treeContainer);
    
    if (!treeContainer) {
        console.error('dialogDeviceTree element NOT FOUND');
        return;
    }
    
    const allChannels = window.transyxAllChannels || transyxAllChannels;
    const allDevices = window.transyxAllDevices || transyxAllDevices;
    
    console.warn('allChannels:', allChannels);
    console.warn('allChannels length:', allChannels ? allChannels.length : 'undefined');
    
    if (!allChannels || allChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    allChannels.forEach(channel => {
        const channelDevices = allDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = dialogExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="window.toggleTransyxDialogChannel(${channel.channel_no})" style="padding: 4px 6px; font-size: 12px;">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}" style="font-size: 10px;">▶</span>
                    <span style="font-size: 11px;">[C]</span>
                    <span style="font-size: 12px;">通道${channel.channel_no} - ${channel.channel_name}</span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="dialogDeviceList-${channel.channel_no}" style="margin-left: 10px;">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = dialogSelectedDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="window.selectTransyxDialogDevice(${device.device_no})" 
                         id="dialogDeviceItem-${device.device_no}"
                         style="padding: 3px 6px; font-size: 11px; cursor: pointer;">
                        <span style="font-size: 10px;">[D]</span>
                        <span>${device.device_name}</span>
                    </div>
                `;
            });
        } else {
            treeHtml += `
                <div style="padding: 3px 6px; color: #999; font-size: 11px;">
                    暂无设备
                </div>
            `;
        }
        
        treeHtml += `
                </div>
            </div>
        `;
    });
    
    treeContainer.innerHTML = treeHtml;
    console.log('Dialog device tree rendered successfully');
}

function toggleTransyxDialogChannel(channelNo) {
    dialogExpandedChannels[channelNo] = dialogExpandedChannels[channelNo] === false ? true : false;
    
    const deviceList = document.getElementById(`dialogDeviceList-${channelNo}`);
    const toggleIcon = document.querySelector(`#dialogDeviceList-${channelNo}`).previousElementSibling.querySelector('.tree-toggle');
    
    if (dialogExpandedChannels[channelNo]) {
        deviceList.classList.add('expanded');
        toggleIcon.classList.add('expanded');
    } else {
        deviceList.classList.remove('expanded');
        toggleIcon.classList.remove('expanded');
    }
}

function handleTransyxDialogTreeClick(event) {
    console.log('handleTransyxDialogTreeClick called, target:', event.target);
    
    const deviceItem = event.target.closest('.tree-device-item');
    if (deviceItem) {
        const deviceNo = parseInt(deviceItem.id.replace('dialogDeviceItem-', ''));
        console.log('Clicked device item, deviceNo:', deviceNo);
        selectTransyxDialogDevice(deviceNo);
        return;
    }
    
    const channelHeader = event.target.closest('.tree-channel-header');
    if (channelHeader) {
        const channelNo = parseInt(event.target.textContent.match(/通道(\d+)/)[1]);
        console.log('Clicked channel header, channelNo:', channelNo);
        toggleTransyxDialogChannel(channelNo);
        return;
    }
}

function selectTransyxDialogDevice(deviceNo) {
    console.log('Select Dialog device:', deviceNo);
    dialogSelectedDeviceNo = deviceNo;
    
    document.querySelectorAll('#dialogDeviceTree .tree-device-item').forEach(item => {
        item.classList.remove('selected');
    });
    
    const selectedItem = document.getElementById(`dialogDeviceItem-${deviceNo}`);
    if (selectedItem) {
        selectedItem.classList.add('selected');
    }
    
    loadDialogYXList(deviceNo);
}

function loadDialogYXList(deviceNo) {
    console.log('Loading YX list for dialog device:', deviceNo);
    console.log('transyxAllYX length:', transyxAllYX.length);
    const deviceYX = transyxAllYX.filter(yx => yx.device_no === deviceNo);
    console.log('Filtered deviceYX length:', deviceYX.length);
    const yxListContainer = document.getElementById('dialogYXList');
    
    if (!yxListContainer) {
        console.error('dialogYXList element NOT FOUND');
        return;
    }
    
    console.log('dialogYXList element found, rendering...');
    
    const selectAllCheckbox = document.getElementById('selectAllDialogYX');
    if (selectAllCheckbox) {
        selectAllCheckbox.checked = false;
    }
    
    if (!deviceYX || deviceYX.length === 0) {
        yxListContainer.innerHTML = '<div style="padding: 40px; text-align: center; color: #999;">该设备暂无遥信数据</div>';
        return;
    }
    
    let html = '<table style="width: 100%; border-collapse: collapse; font-size: 12px;">';
    html += '<thead><tr style="background: #f5f5f5;">';
    html += '<th style="width: 30px; padding: 4px; border: 1px solid #e0e0e0;">选择</th>';
    html += '<th style="padding: 4px; border: 1px solid #e0e0e0;">遥信号</th>';
    html += '<th style="padding: 4px; border: 1px solid #e0e0e0;">遥信名称</th>';
    html += '<th style="padding: 4px; border: 1px solid #e0e0e0;">描述</th>';
    html += '</tr></thead><tbody>';
    
    deviceYX.forEach((yx, index) => {
        html += `<tr>`;
        html += `<td style="text-align: center; padding: 4px; border: 1px solid #e0e0e0;">`;
        html += `<input type="checkbox" class="dialog-yx-checkbox" data-device-no="${yx.device_no}" data-yx-no="${yx.yx_no}">`;
        html += `</td>`;
        html += `<td style="padding: 4px; border: 1px solid #e0e0e0;">${yx.yx_no}</td>`;
        html += `<td style="padding: 4px; border: 1px solid #e0e0e0;">${yx.yx_name || '-'}</td>`;
        html += `<td style="padding: 4px; border: 1px solid #e0e0e0;">${yx.yx_desc || '-'}</td>`;
        html += `</tr>`;
    });
    
    html += '</tbody></table>';
    yxListContainer.innerHTML = html;
    console.log('YX list rendered successfully');
}

function toggleSelectAllDialogYX(checked) {
    const checkboxes = document.querySelectorAll('.dialog-yx-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = checked;
    });
}

function closeTransyxDialog() {
    const dialog = document.getElementById('editDialog');
    dialog.style.display = 'none';
    
    const dialogBox = dialog.querySelector('.dialog-box');
    if (dialogBox) {
        dialogBox.style.width = '';
        dialogBox.style.maxWidth = '';
    }
    
    currentEditingTransyx = null;
    dialogSelectedDeviceNo = null;
}

function updateSourceYXList() {
    const sourceDeviceNo = parseInt(document.getElementById('editTransyxSourceDevice').value);
    const sourceDeviceYX = transyxAllYX.filter(yx => yx.device_no === sourceDeviceNo);
    const selectEl = document.getElementById('editTransyxSourceYXNo');
    
    if (selectEl) {
        selectEl.innerHTML = sourceDeviceYX.map(yx => `
            <option value="${yx.yx_no}">
                ${yx.yx_no} - ${yx.yx_name}
            </option>
        `).join('');
    }
}

function getSelectedDialogYX() {
    const checkboxes = document.querySelectorAll('.dialog-yx-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        selected.push({
            device_no: parseInt(cb.getAttribute('data-device-no')),
            yx_no: parseInt(cb.getAttribute('data-yx-no'))
        });
    });
    return selected;
}

async function saveTransyx() {
    if (currentEditingTransyx) {
        const gatewayNo = parseInt(document.getElementById('editTransyxGatewayNo').value);
        const transNo = parseInt(document.getElementById('editTransyxNo').value);
        const sourceDeviceNo = parseInt(document.getElementById('editTransyxSourceDevice').value);
        const sourceYXNo = parseInt(document.getElementById('editTransyxSourceYXNo').value);
        const isReserve = document.getElementById('editTransyxIsReserve').value === 'true';
        
        const transyxData = {
            gateway_no: gatewayNo,
            trans_no: transNo,
            device_no: sourceDeviceNo,
            yx_no: sourceYXNo,
            is_reserve: isReserve,
            yx_value: currentEditingTransyx.yx_value || 0,
            need_upload: currentEditingTransyx.need_upload || false,
            value_valid: currentEditingTransyx.value_valid || false
        };
        
        try {
            const index = transyxAllTransyx.findIndex(t => t === currentEditingTransyx);
            const result = await API.updateTransYX(index, transyxData);
            
            if (result.success) {
                alert('转发更新成功');
                closeTransyxDialog();
                await loadTransyxData();
                if (selectedTransyxDeviceNo) {
                    loadDeviceTransyx(selectedTransyxDeviceNo);
                }
            } else {
                alert('保存失败: ' + result.message);
            }
        } catch (error) {
            console.error('Save Transyx error:', error);
            alert('保存转发失败');
        }
        return;
    }
    
    const selectedYX = getSelectedDialogYX();
    if (selectedYX.length === 0) {
        alert('请先勾选要转发的遥信');
        return;
    }
    
    const isReserve = document.getElementById('dialogIsReserve').value === 'true';
    const gatewayNo = selectedTransyxDeviceNo;
    
    const existingTransyx = transyxAllTransyx.filter(t => t.gateway_no === gatewayNo);
    const existingKeys = existingTransyx.map(t => `${t.device_no}-${t.yx_no}`);
    
    const duplicateYX = [];
    selectedYX.forEach(yx => {
        const key = `${yx.device_no}-${yx.yx_no}`;
        if (existingKeys.includes(key)) {
            duplicateYX.push(yx);
        }
    });
    
    if (duplicateYX.length > 0) {
        alert('以下遥信已存在转发记录，无法重复添加：\n' + 
              duplicateYX.map(yx => `设备${yx.device_no} - 遥信号${yx.yx_no}`).join('\n'));
        return;
    }
    
    let maxTransNo = 0;
    if (existingTransyx.length > 0) {
        maxTransNo = Math.max(...existingTransyx.map(t => t.trans_no));
    }
    
    if (!confirm(`确定要添加 ${selectedYX.length} 条转发记录吗？\n转发点号将从 ${maxTransNo + 1} 开始分配`)) {
        return;
    }
    
    try {
        let successCount = 0;
        let currentTransNo = maxTransNo;
        
        for (let i = 0; i < selectedYX.length; i++) {
            currentTransNo++;
            const yx = selectedYX[i];
            
            const transyxData = {
                gateway_no: gatewayNo,
                trans_no: currentTransNo,
                device_no: yx.device_no,
                yx_no: yx.yx_no,
                is_reserve: isReserve,
                yx_value: 0,
                need_upload: false,
                value_valid: false
            };
            
            const result = await API.createTransYX(transyxData);
            if (result.success) {
                successCount++;
            } else {
                console.error('Create Transyx failed for device_no:', yx.device_no, 'yx_no:', yx.yx_no, result.message);
            }
        }
        
        alert('添加完成，成功 ' + successCount + ' 条，失败 ' + (selectedYX.length - successCount) + ' 条');
        closeTransyxDialog();
        await loadTransyxData();
        
        console.log('After reload - total transyx:', transyxAllTransyx.length);
        console.log('Selected device:', selectedTransyxDeviceNo);
        const newDeviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
        console.log('Device transyx count after reload:', newDeviceTransyx.length);
        
        if (selectedTransyxDeviceNo) {
            loadDeviceTransyx(selectedTransyxDeviceNo);
        }
    } catch (error) {
        console.error('Save Transyx batch error:', error);
        alert('批量添加转发失败');
    }
}

function toggleSelectAllTransyx(checked) {
    const checkboxes = document.querySelectorAll('.transyx-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = checked;
    });
}

function getSelectedTransyx() {
    if (!selectedTransyxDeviceNo) {
        return [];
    }
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
    const checkboxes = document.querySelectorAll('.transyx-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        const index = parseInt(cb.getAttribute('data-index'));
        if (index >= 0 && index < deviceTransyx.length) {
            selected.push(deviceTransyx[index]);
        }
    });
    return selected;
}

function copyTransyx() {
    if (!selectedTransyxDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    const selected = getSelectedTransyx();
    if (selected.length === 0) {
        alert('请先勾选要复制的转发');
        return;
    }
    transyxClipboard = JSON.parse(JSON.stringify(selected));
    console.log('Copied', transyxClipboard.length, 'Transyx items to clipboard');
    alert('已复制 ' + transyxClipboard.length + ' 条转发');
}

async function pasteTransyx() {
    if (!selectedTransyxDeviceNo) {
        alert('请先从左侧选择目标设备');
        return;
    }
    if (!transyxClipboard || transyxClipboard.length === 0) {
        alert('剪贴板为空，请先复制转发');
        return;
    }
    
    const deviceTransyx = transyxAllTransyx.filter(t => t.gateway_no === selectedTransyxDeviceNo);
    const existingTransNos = deviceTransyx.map(t => t.trans_no);
    
    const duplicateTransNos = [];
    transyxClipboard.forEach(t => {
        if (existingTransNos.includes(t.trans_no)) {
            duplicateTransNos.push(t.trans_no);
        }
    });
    
    if (duplicateTransNos.length > 0) {
        alert('粘贴失败：当前设备已存在转发点号 ' + duplicateTransNos.join(', ') + '，与粘贴的转发点号重复');
        return;
    }
    
    if (!confirm('确定要粘贴 ' + transyxClipboard.length + ' 条转发到当前设备吗？')) {
        return;
    }
    
    try {
        let successCount = 0;
        for (let i = 0; i < transyxClipboard.length; i++) {
            const t = transyxClipboard[i];
            const newTransyx = {
                gateway_no: selectedTransyxDeviceNo,
                trans_no: t.trans_no,
                device_no: t.device_no,
                yx_no: t.yx_no,
                is_reserve: t.is_reserve,
                yx_value: 0,
                need_upload: false,
                value_valid: false
            };
            
            const result = await API.createTransYX(newTransyx);
            if (result.success) {
                successCount++;
            } else {
                console.error('Paste Transyx failed for trans_no:', t.trans_no, result.message);
            }
        }
        
        alert('粘贴完成，成功 ' + successCount + ' 条，失败 ' + (transyxClipboard.length - successCount) + ' 条');
        await loadTransyxData();
        loadDeviceTransyx(selectedTransyxDeviceNo);
    } catch (error) {
        console.error('Paste Transyx error:', error);
        alert('粘贴转发失败');
    }
}

document.addEventListener('DOMContentLoaded', function() {
    const addTransyxBtn = document.getElementById('addTransyxBtn');
    if (addTransyxBtn) {
        addTransyxBtn.addEventListener('click', addTransyx);
    }
    
    const copyTransyxBtn = document.getElementById('copyTransyxBtn');
    if (copyTransyxBtn) {
        copyTransyxBtn.addEventListener('click', copyTransyx);
    }
    
    const pasteTransyxBtn = document.getElementById('pasteTransyxBtn');
    if (pasteTransyxBtn) {
        pasteTransyxBtn.addEventListener('click', pasteTransyx);
    }
    
    // 启动WebSocket连接
    connectTransyxWebSocket();
});

window.loadTransyxData = loadTransyxData;
window.renderTransyxDeviceTree = renderTransyxDeviceTree;
window.toggleTransyxChannel = toggleTransyxChannel;
window.selectTransyxDevice = selectTransyxDevice;
window.editTransyxByIndex = editTransyxByIndex;
window.deleteTransyxByIndex = deleteTransyxByIndex;
window.addTransyx = addTransyx;
window.toggleSelectAllTransyx = toggleSelectAllTransyx;
window.transyxAllChannels = transyxAllChannels;
window.transyxAllDevices = transyxAllDevices;
window.transyxAllYX = transyxAllYX;
window.transyxAllTransyx = transyxAllTransyx;
window.copyTransyx = copyTransyx;
window.pasteTransyx = pasteTransyx;
window.updateSourceYXList = updateSourceYXList;
window.toggleTransyxDialogChannel = toggleTransyxDialogChannel;
window.selectTransyxDialogDevice = selectTransyxDialogDevice;
window.toggleSelectAllDialogYX = toggleSelectAllDialogYX;
window.connectTransyxWebSocket = connectTransyxWebSocket;
window.handleTransYXBinaryData = handleTransYXBinaryData;
window.handleTransyxYXBinaryData = handleTransyxYXBinaryData;