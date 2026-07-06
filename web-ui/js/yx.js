// 遥信管理JavaScript
console.log('yx.js loaded successfully - v1.5');
// 注意：不使用alert以免干扰用户体验

let currentEditingYX = null;
let yxAllYX = [];
let yxAllChannels = [];
let yxAllDevices = [];
let selectedDeviceNo = null;
let expandedChannels = {};
let yxClippboard = [];
let yxWebSocket = null;
let yxWebSocketReconnectTimer = null;
let yxWebSocketReconnectDelay = 3000;
let yxWebSocketManualClose = false;

async function loadYXData() {
    console.log('Loading YX data...');
    try {
        const [yxResult, channelsResult, devicesResult] = await Promise.all([
            API.getYX(),
            API.getChannels(),
            API.getDevices()
        ]);
        
        if (yxResult.success) {
            yxAllYX = yxResult.data || [];
            console.log('YX loaded:', yxAllYX.length);
        } else {
            console.error('加载遥信数据失败:', yxResult.message);
            yxAllYX = [];
        }
        
        if (channelsResult.success) {
            yxAllChannels = channelsResult.data || [];
            console.log('Channels loaded:', yxAllChannels.length);
        } else {
            console.error('加载通道数据失败:', channelsResult.message);
            yxAllChannels = [];
        }
        
        if (devicesResult.success) {
            yxAllDevices = devicesResult.data || [];
            console.log('Devices loaded:', yxAllDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            yxAllDevices = [];
        }
        
        renderDeviceTree();
        
    } catch (error) {
        console.error('Load YX error:', error);
    }
}

function renderDeviceTree() {
    console.log('Rendering device tree...');
    const treeContainer = document.getElementById('deviceTree');
    
    if (!treeContainer) {
        console.error('deviceTree element not found');
        return;
    }
    
    if (!yxAllChannels || yxAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    yxAllChannels.forEach(channel => {
        const channelDevices = yxAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = expandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleChannel(${channel.channel_no})">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}">▶</span>
                    <span class="tree-icon channel-icon">[C]</span>
                    <span class="tree-label" title="通道${channel.channel_no} - ${channel.channel_name}">
                        通道${channel.channel_no} - ${channel.channel_name}
                    </span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="deviceList-${channel.channel_no}">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = selectedDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectDevice(${device.device_no})" 
                         id="deviceItem-${device.device_no}">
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
    console.log('Device tree rendered');
}

function toggleChannel(channelNo) {
    console.log('Toggle channel:', channelNo);
    expandedChannels[channelNo] = expandedChannels[channelNo] === false ? true : false;
    
    const deviceList = document.getElementById(`deviceList-${channelNo}`);
    const toggleIcon = document.querySelector(`#deviceList-${channelNo}`).previousElementSibling.querySelector('.tree-toggle');
    
    if (expandedChannels[channelNo]) {
        deviceList.classList.add('expanded');
        toggleIcon.classList.add('expanded');
    } else {
        deviceList.classList.remove('expanded');
        toggleIcon.classList.remove('expanded');
    }
}

function selectDevice(deviceNo) {
    console.log('Select device:', deviceNo);
    selectedDeviceNo = deviceNo;
    
    document.querySelectorAll('.tree-device-item').forEach(item => {
        item.classList.remove('selected');
    });
    
    const selectedItem = document.getElementById(`deviceItem-${deviceNo}`);
    if (selectedItem) {
        selectedItem.classList.add('selected');
    }
    
    const device = yxAllDevices.find(d => d.device_no === deviceNo);
    const deviceInfo = document.getElementById('selectedDeviceInfo');
    if (deviceInfo && device) {
        deviceInfo.textContent = `当前设备: ${device.device_name} (设备号: ${device.device_no})`;
    }
    
    loadDeviceYX(deviceNo);
}

function loadDeviceYX(deviceNo) {
    console.log('Loading YX for device:', deviceNo);
    const deviceYX = yxAllYX.filter(yx => yx.device_no === deviceNo);
    console.log('Device YX count:', deviceYX.length);
    renderYXTable(deviceYX);
}

function renderYXTable(yxList) {
    console.log('Rendering YX table, count:', yxList.length);
    const tbody = document.getElementById('yxTableBody');
    const selectAllCheckbox = document.getElementById('selectAllYX');
    
    if (!tbody) {
        console.error('yxTableBody not found');
        return;
    }
    
    const selectedKeys = new Set();
    const checkboxes = document.querySelectorAll('.yx-checkbox:checked');
    checkboxes.forEach(cb => {
        const index = parseInt(cb.dataset.index);
        if (index >= 0 && index < yxList.length) {
            const yx = yxList[index];
            selectedKeys.add(`${yx.device_no}-${yx.yx_no}`);
        }
    });
    
    tbody.innerHTML = '';
    
    if (!yxList || yxList.length === 0) {
        tbody.innerHTML = '<tr><td colspan="8" style="text-align: center; padding: 40px; color: #999;">该设备暂无遥信数据</td></tr>';
        return;
    }
    
    yxList.forEach((yx, index) => {
        const row = document.createElement('tr');
        const isSelected = selectedKeys.has(`${yx.device_no}-${yx.yx_no}`);
        row.innerHTML = `
            <td style="text-align: center;">
                <input type="checkbox" class="yx-checkbox" data-index="${index}" ${isSelected ? 'checked' : ''}>
            </td>
            <td>${yx.yx_no}</td>
            <td>${yx.yx_name}</td>
            <td>${yx.is_reserve ? '是' : '否'}</td>
            <td>${yx.soe_flag ? '是' : '否'}</td>
            <td class="${yx.value ? 'status-online' : 'status-offline'}">${yx.value ? '合' : '分'}</td>
            <td>${yx.fresh_tick ? formatTime(yx.fresh_tick * 1000) : '-'}</td>
            <td>
                <button class="btn-small btn-secondary" onclick="setYXValue(${yx.device_no}, ${yx.yx_no}, 0)" title="置分">置分</button>
                <button class="btn-small btn-primary" onclick="setYXValue(${yx.device_no}, ${yx.yx_no}, 1)" title="置合">置合</button>
                <button class="btn-small btn-primary" onclick="editYX(${index})">编辑</button>
                <button class="btn-small btn-delete" onclick="deleteYX(${index})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
    
    if (selectAllCheckbox) {
        selectAllCheckbox.checked = selectedKeys.size === yxList.length && yxList.length > 0;
    }
}

function formatTime(timestamp) {
    if (!timestamp) return '-';
    const date = new Date(timestamp);
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    const h = String(date.getHours()).padStart(2, '0');
    const min = String(date.getMinutes()).padStart(2, '0');
    const s = String(date.getSeconds()).padStart(2, '0');
    return `${y}-${m}-${d} ${h}:${min}:${s}`;
}

function editYX(index) {
    console.log('Edit YX index:', index);
    const deviceYX = yxAllYX.filter(yx => yx.device_no === selectedDeviceNo);
    if (index >= 0 && index < deviceYX.length) {
        const yx = deviceYX[index];
        currentEditingYX = yx;
        showYXDialog('编辑遥信', yx);
    }
}

function deleteYX(index) {
    console.log('Delete YX index:', index);
    const deviceYX = yxAllYX.filter(yx => yx.device_no === selectedDeviceNo);
    if (index >= 0 && index < deviceYX.length) {
        const yx = deviceYX[index];
        const actualIndex = yxAllYX.findIndex(y => y === yx);
        
        if (confirm(`确定要删除遥信 ${yx.yx_no} - ${yx.yx_name} 吗？`)) {
            if (actualIndex >= 0) {
                API.deleteYX(actualIndex).then(result => {
                    if (result.success) {
                        alert('遥信删除成功');
                        loadYXData();
                    } else {
                        alert('删除失败: ' + result.message);
                    }
                });
            }
        }
    }
}

async function setYXValue(deviceNo, yxNo, value) {
    console.log('Set YX value:', deviceNo, yxNo, value);
    const action = value === 1 ? '置合' : '置分';
    
    if (!confirm(`确定要对设备 ${deviceNo} 的遥信 ${yxNo} 执行${action}操作吗？`)) {
        return;
    }
    
    try {
        const result = await API.setYXValue(deviceNo, yxNo, value);
        if (result.success) {
            alert(`${action}成功！`);
            loadDeviceYX(selectedDeviceNo);
        } else {
            alert(`${action}失败: ` + result.message);
        }
    } catch (error) {
        console.error('Set YX value error:', error);
        alert(`${action}失败: ` + error.message);
    }
}

function addYX() {
    console.log('Add YX, selected device:', selectedDeviceNo);
    if (!selectedDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    
    const deviceYX = yxAllYX.filter(yx => yx.device_no === selectedDeviceNo);
    let maxYXNo = 0;
    if (deviceYX.length > 0) {
        maxYXNo = Math.max(...deviceYX.map(yx => yx.yx_no));
    }
    const newYXNo = maxYXNo + 1;
    const newYXIndex = (selectedDeviceNo << 16) | newYXNo;
    
    console.log('New YX no:', newYXNo, 'YX index:', newYXIndex);
    
    currentEditingYX = null;
    showYXDialog('添加遥信', null, selectedDeviceNo, newYXNo, newYXIndex);
}

function showYXDialog(title, data, defaultDeviceNo = null, defaultYXNo = null, defaultYXIndex = null) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    const deviceNo = data ? data.device_no : defaultDeviceNo;
    
    let yxNoValue = '';
    if (data) {
        yxNoValue = data.yx_no;
    } else if (defaultYXNo !== null) {
        yxNoValue = defaultYXNo;
    }
    
    let yxIndexValue = '';
    if (data && data.yx_index !== undefined) {
        yxIndexValue = data.yx_index;
    } else if (defaultYXIndex !== null) {
        yxIndexValue = defaultYXIndex;
    }
    
    dialogBody.innerHTML = `
        <div class="form-row">
            <div class="form-field">
                <label>遥信号 *</label>
                <input type="number" id="editYXNo" value="${yxNoValue}" ${data ? 'readonly' : ''} required>
            </div>
            <div class="form-field">
                <label>遥信索引</label>
                <input type="number" id="editYXIndex" value="${yxIndexValue}" readonly title="高16位为设备号，低16位为遥信号">
            </div>
        </div>
        <div class="form-field">
            <label>所属设备</label>
            <select id="editYXDeviceNo">
                ${yxAllDevices.map(d => `
                    <option value="${d.device_no}" ${deviceNo === d.device_no ? 'selected' : ''}>
                        ${d.device_name} (${d.device_no})
                    </option>
                `).join('')}
            </select>
        </div>
        <div class="form-field">
            <label>遥信名称 *</label>
            <input type="text" id="editYXName" value="${data ? data.yx_name : ''}" required>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>遥信类型</label>
                <select id="editYXType">
                    <option value="0" ${data && data.yx_type === 0 ? 'selected' : ''}>单点遥信</option>
                    <option value="1" ${data && data.yx_type === 1 ? 'selected' : ''}>双点遥信</option>
                </select>
            </div>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>0值描述</label>
                <input type="text" id="editYXValue0Desc" value="${data ? data.value0_dec : '分'}">
            </div>
            <div class="form-field">
                <label>1值描述</label>
                <input type="text" id="editYXValue1Desc" value="${data ? data.value1_dec : '合'}">
            </div>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>是否取反</label>
                <select id="editYXIsReserve">
                    <option value="false" ${!data || data.is_reserve === false ? 'selected' : ''}>否</option>
                    <option value="true" ${data && data.is_reserve === true ? 'selected' : ''}>是</option>
                </select>
            </div>
            <div class="form-field">
                <label>SOE告警</label>
                <select id="editYXSoeFlag">
                    <option value="false" ${!data || data.soe_flag === false ? 'selected' : ''}>否</option>
                    <option value="true" ${data && data.soe_flag === true ? 'selected' : ''}>是</option>
                </select>
            </div>
        </div>
    `;
    
    dialog.style.display = 'flex';
    document.getElementById('saveBtn').style.display = 'block';
    document.getElementById('saveBtn').onclick = saveYX;
    document.getElementById('cancelBtn').onclick = closeYXDialog;
}

function closeYXDialog() {
    document.getElementById('editDialog').style.display = 'none';
    currentEditingYX = null;
}

async function saveYX() {
    const yxNo = parseInt(document.getElementById('editYXNo').value);
    const deviceNo = parseInt(document.getElementById('editYXDeviceNo').value);
    const yxIndex = (deviceNo << 16) | yxNo;
    
    const yxData = {
        yx_no: yxNo,
        yx_index: yxIndex,
        device_no: deviceNo,
        yx_name: document.getElementById('editYXName').value,
        yx_type: parseInt(document.getElementById('editYXType').value),
        value0_dec: document.getElementById('editYXValue0Desc').value,
        value1_dec: document.getElementById('editYXValue1Desc').value,
        is_reserve: document.getElementById('editYXIsReserve').value === 'true',
        soe_flag: document.getElementById('editYXSoeFlag').value === 'true',
        value: 0,
        fresh_tick: 0
    };
    
    if (!yxData.yx_name) {
        alert('请填写遥信名称');
        return;
    }
    
    try {
        let result;
        if (currentEditingYX) {
            const index = yxAllYX.findIndex(y => y === currentEditingYX);
            result = await API.updateYX(index, yxData);
        } else {
            result = await API.createYX(yxData);
        }
        
        if (result.success) {
            alert(currentEditingYX ? '遥信更新成功' : '遥信创建成功');
            closeYXDialog();
            loadYXData();
        } else {
            alert('保存失败: ' + result.message);
        }
    } catch (error) {
        console.error('Save YX error:', error);
        alert('保存遥信失败');
    }
}

function toggleSelectAllYX(checked) {
    const checkboxes = document.querySelectorAll('.yx-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = checked;
    });
}

function getSelectedYX() {
    if (!selectedDeviceNo) {
        return [];
    }
    const deviceYX = yxAllYX.filter(yx => yx.device_no === selectedDeviceNo);
    const checkboxes = document.querySelectorAll('.yx-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        const index = parseInt(cb.getAttribute('data-index'));
        if (index >= 0 && index < deviceYX.length) {
            selected.push(deviceYX[index]);
        }
    });
    return selected;
}

function copyYX() {
    if (!selectedDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    const selected = getSelectedYX();
    if (selected.length === 0) {
        alert('请先勾选要复制的遥信');
        return;
    }
    yxClippboard = JSON.parse(JSON.stringify(selected));
    console.log('Copied', yxClippboard.length, 'YX items to clipboard');
    alert('已复制 ' + yxClippboard.length + ' 条遥信');
}

async function pasteYX() {
    if (!selectedDeviceNo) {
        alert('请先从左侧选择目标设备');
        return;
    }
    if (!yxClippboard || yxClippboard.length === 0) {
        alert('剪贴板为空，请先复制遥信');
        return;
    }
    
    const deviceYX = yxAllYX.filter(yx => yx.device_no === selectedDeviceNo);
    const existingYXNos = deviceYX.map(yx => yx.yx_no);
    
    const duplicateYXNos = [];
    yxClippboard.forEach(yx => {
        if (existingYXNos.includes(yx.yx_no)) {
            duplicateYXNos.push(yx.yx_no);
        }
    });
    
    if (duplicateYXNos.length > 0) {
        alert('粘贴失败：当前设备已存在遥信号 ' + duplicateYXNos.join(', ') + '，与粘贴的遥信号重复');
        return;
    }
    
    if (!confirm('确定要粘贴 ' + yxClippboard.length + ' 条遥信到当前设备吗？')) {
        return;
    }
    
    try {
        let successCount = 0;
        for (let i = 0; i < yxClippboard.length; i++) {
            const yx = yxClippboard[i];
            const newYX = {
                yx_no: yx.yx_no,
                yx_index: (selectedDeviceNo << 16) | yx.yx_no,
                device_no: selectedDeviceNo,
                yx_name: yx.yx_name,
                yx_type: yx.yx_type,
                value0_desc: yx.value0_desc,
                value1_desc: yx.value1_desc,
                value: 0,
                fresh_tick: 0
            };
            
            const result = await API.createYX(newYX);
            if (result.success) {
                successCount++;
            } else {
                console.error('Paste YX failed for yx_no:', yx.yx_no, result.message);
            }
        }
        
        alert('粘贴完成，成功 ' + successCount + ' 条，失败 ' + (yxClippboard.length - successCount) + ' 条');
        await loadYXData();
        
        // 刷新遥信显示：重新加载当前设备的遥信数据
        loadDeviceYX(selectedDeviceNo);
    } catch (error) {
        console.error('Paste YX error:', error);
        alert('粘贴遥信失败');
    }
}

document.addEventListener('DOMContentLoaded', function() {
    const addYXBtn = document.getElementById('addYXBtn');
    if (addYXBtn) {
        addYXBtn.addEventListener('click', addYX);
    }
    
    const copyYXBtn = document.getElementById('copyYXBtn');
    if (copyYXBtn) {
        copyYXBtn.addEventListener('click', copyYX);
    }
    
    const pasteYXBtn = document.getElementById('pasteYXBtn');
    if (pasteYXBtn) {
        pasteYXBtn.addEventListener('click', pasteYX);
    }
});

function connectYXWebSocket() {
    if (yxWebSocket) {
        yxWebSocket.close();
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    yxWebSocket = new WebSocket(wsUrl);

    yxWebSocket.onopen = function() {
        console.log('YX WebSocket connection established');
        yxWebSocketReconnectDelay = 3000;
    };

    yxWebSocket.onmessage = function(event) {
        if (event.data instanceof Blob) {
            const reader = new FileReader();
            reader.onload = function() {
                const buffer = new Uint8Array(reader.result);
                handleYXBinaryData(buffer);
            };
            reader.readAsArrayBuffer(event.data);
        }
    };

    yxWebSocket.onclose = function(event) {
        console.log('YX WebSocket connection closed, code:', event.code, 'reason:', event.reason);
        if (!yxWebSocketManualClose) {
            scheduleYXReconnect();
        }
    };

    yxWebSocket.onerror = function(error) {
        console.error('YX WebSocket error:', error);
        if (!yxWebSocketManualClose) {
            scheduleYXReconnect();
        }
    };
}

function scheduleYXReconnect() {
    if (yxWebSocketReconnectTimer) {
        clearTimeout(yxWebSocketReconnectTimer);
    }
    console.log('YX WebSocket reconnecting in', yxWebSocketReconnectDelay, 'ms');
    yxWebSocketReconnectTimer = setTimeout(function() {
        connectYXWebSocket();
        yxWebSocketReconnectDelay = Math.min(yxWebSocketReconnectDelay * 2, 30000);
    }, yxWebSocketReconnectDelay);
}

function closeYXWebSocket() {
    yxWebSocketManualClose = true;
    if (yxWebSocketReconnectTimer) {
        clearTimeout(yxWebSocketReconnectTimer);
    }
    if (yxWebSocket) {
        yxWebSocket.close();
    }
}

function handleYXBinaryData(buffer) {
    if (buffer.length < 6 || buffer[0] !== 0x59) {
        return;
    }

    const deviceNo = (buffer[1] << 8) | buffer[2];
    const yxNo = (buffer[3] << 8) | buffer[4];
    const value = buffer[5];

    const key = `${deviceNo}-${yxNo}`;
    const yxIndex = yxAllYX.findIndex(yx => yx.device_no === deviceNo && yx.yx_no === yxNo);
    
    if (yxIndex !== -1) {
        yxAllYX[yxIndex].value = value;
        yxAllYX[yxIndex].fresh_tick = Math.floor(Date.now() / 1000);
        
        if (selectedDeviceNo === deviceNo) {
            loadDeviceYX(selectedDeviceNo);
        }
    }
}

window.loadYXData = loadYXData;
window.renderDeviceTree = renderDeviceTree;
window.toggleChannel = toggleChannel;
window.selectDevice = selectDevice;
window.editYX = editYX;
window.deleteYX = deleteYX;
window.addYX = addYX;
window.toggleSelectAllYX = toggleSelectAllYX;
window.copyYX = copyYX;
window.pasteYX = pasteYX;

document.addEventListener('DOMContentLoaded', function() {
    connectYXWebSocket();
});