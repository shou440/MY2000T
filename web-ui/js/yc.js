// 遥测管理JavaScript
console.log('yc.js loaded successfully - v3.0 - NEW VERSION');

let currentEditingYC = null;
let ycAllYC = [];
let ycAllChannels = [];
let ycAllDevices = [];
let selectedYCDeviceNo = null;
let ycExpandedChannels = {};
let ycClipboard = [];
let ycWebSocket = null;
let ycWebSocketReconnectTimer = null;
let ycWebSocketReconnectDelay = 3000;
let ycWebSocketManualClose = false;

async function loadYCData() {
    console.log('loadYCData called - v2.1');
    console.log('typeof API:', typeof API);
    console.log('typeof API.getChannels:', typeof API?.getChannels);
    
    try {
        console.log('Calling API.getYC, API.getChannels, API.getDevices...');
        const [ycResult, channelsResult, devicesResult] = await Promise.all([
            API.getYC(),
            API.getChannels(),
            API.getDevices()
        ]);
        
        console.log('ycResult:', ycResult);
        console.log('channelsResult:', channelsResult);
        console.log('devicesResult:', devicesResult);
        
        if (ycResult.success) {
            ycAllYC = ycResult.data || [];
            console.log('YC loaded:', ycAllYC.length);
        } else {
            console.error('加载遥测数据失败:', ycResult.message);
            ycAllYC = [];
        }
        
        if (channelsResult.success) {
            ycAllChannels = channelsResult.data || [];
            console.log('YC Channels loaded:', ycAllChannels.length);
        } else {
            console.error('加载通道数据失败:', channelsResult.message);
            ycAllChannels = [];
        }
        
        if (devicesResult.success) {
            ycAllDevices = devicesResult.data || [];
            console.log('YC Devices loaded:', ycAllDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            ycAllDevices = [];
        }
        
        console.log('ycAllChannels:', ycAllChannels);
        console.log('ycAllDevices:', ycAllDevices);
        
        renderYCDeviceTree();
        
    } catch (error) {
        console.error('Load YC error:', error);
    }
}

function renderYCDeviceTree() {
    console.log('renderYCDeviceTree called');
    const treeContainer = document.getElementById('ycDeviceTree');
    
    if (!treeContainer) {
        console.error('ycDeviceTree element NOT FOUND');
        return;
    }
    
    console.log('ycDeviceTree element found');
    console.log('ycAllChannels length:', ycAllChannels.length);
    
    if (!ycAllChannels || ycAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        console.log('No channels data, showing empty message');
        return;
    }
    
    let treeHtml = '';
    
    ycAllChannels.forEach(channel => {
        const channelDevices = ycAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = ycExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleYCChannel(${channel.channel_no})">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}">▶</span>
                    <span class="tree-icon channel-icon">[C]</span>
                    <span class="tree-label" title="通道${channel.channel_no} - ${channel.channel_name}">
                        通道${channel.channel_no} - ${channel.channel_name}
                    </span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="ycDeviceList-${channel.channel_no}">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = selectedYCDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectYCDevice(${device.device_no})" 
                         id="ycDeviceItem-${device.device_no}">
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
    console.log('YC Device tree rendered');
}

function toggleYCChannel(channelNo) {
    console.log('Toggle YC channel:', channelNo);
    ycExpandedChannels[channelNo] = ycExpandedChannels[channelNo] === false ? true : false;
    
    const deviceList = document.getElementById(`ycDeviceList-${channelNo}`);
    const toggleIcon = document.querySelector(`#ycDeviceList-${channelNo}`).previousElementSibling.querySelector('.tree-toggle');
    
    if (ycExpandedChannels[channelNo]) {
        deviceList.classList.add('expanded');
        toggleIcon.classList.add('expanded');
    } else {
        deviceList.classList.remove('expanded');
        toggleIcon.classList.remove('expanded');
    }
}

function selectYCDevice(deviceNo) {
    console.log('Select YC device:', deviceNo);
    selectedYCDeviceNo = deviceNo;
    
    document.querySelectorAll('#ycDeviceTree .tree-device-item').forEach(item => {
        item.classList.remove('selected');
    });
    
    const selectedItem = document.getElementById(`ycDeviceItem-${deviceNo}`);
    if (selectedItem) {
        selectedItem.classList.add('selected');
    }
    
    const device = ycAllDevices.find(d => d.device_no === deviceNo);
    const deviceInfo = document.getElementById('selectedYCDeviceInfo');
    if (deviceInfo && device) {
        deviceInfo.textContent = `当前设备: ${device.device_name} (设备号: ${device.device_no})`;
    }
    
    loadDeviceYC(deviceNo);
}

function loadDeviceYC(deviceNo) {
    console.log('Loading YC for device:', deviceNo);
    const deviceYC = ycAllYC.filter(yc => yc.device_no === deviceNo);
    console.log('Device YC count:', deviceYC.length);
    renderYCTable(deviceYC);
}

function renderYCTable(ycList) {
    console.log('Rendering YC table, count:', ycList.length);
    const tbody = document.getElementById('ycTableBody');
    const selectAllCheckbox = document.getElementById('selectAllYC');
    
    if (!tbody) {
        console.error('ycTableBody not found');
        return;
    }
    
    const selectedKeys = new Set();
    const checkboxes = document.querySelectorAll('.yc-checkbox:checked');
    checkboxes.forEach(cb => {
        const index = parseInt(cb.dataset.index);
        if (index >= 0 && index < ycList.length) {
            const yc = ycList[index];
            selectedKeys.add(`${yc.device_no}-${yc.yc_no}`);
        }
    });
    
    tbody.innerHTML = '';
    
    if (!ycList || ycList.length === 0) {
        tbody.innerHTML = '<tr><td colspan="11" style="text-align: center; padding: 40px; color: #999;">该设备暂无遥测数据</td></tr>';
        return;
    }
    
    ycList.forEach((yc, index) => {
        const row = document.createElement('tr');
        const isSelected = selectedKeys.has(`${yc.device_no}-${yc.yc_no}`);
        row.innerHTML = `
            <td style="text-align: center;">
                <input type="checkbox" class="yc-checkbox" data-index="${index}" ${isSelected ? 'checked' : ''}>
            </td>
            <td>${yc.yc_no}</td>
            <td>${yc.yc_name}</td>
            <td>${yc.yc_weight || yc.unit || '-'}</td>
            <td>${yc.scale !== undefined ? yc.scale : 1}</td>
            <td>${yc.threshod !== undefined ? yc.threshod : '-'}</td>
            <td>${yc.up_limit !== undefined ? yc.up_limit : '-'}</td>
            <td>${yc.low_limit !== undefined ? yc.low_limit : '-'}</td>
            <td>${yc.yc_value !== undefined ? yc.yc_value.toFixed(4) : '-'}</td>
            <td>${yc.fresh_tick ? formatYCTime(yc.fresh_tick * 1000) : '-'}</td>
            <td>
                <button class="btn-small btn-primary" onclick="editYCByIndex(${index})">编辑</button>
                <button class="btn-small btn-delete" onclick="deleteYCByIndex(${index})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
    
    if (selectAllCheckbox) {
        selectAllCheckbox.checked = selectedKeys.size === ycList.length && ycList.length > 0;
    }
}

function formatYCTime(timestamp) {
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

function editYCByIndex(index) {
    console.log('Edit YC by index:', index);
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    if (index >= 0 && index < deviceYC.length) {
        const yc = deviceYC[index];
        currentEditingYC = yc;
        showYCDialog('编辑遥测', yc);
    }
}

function deleteYCByIndex(index) {
    console.log('Delete YC by index:', index);
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    if (index >= 0 && index < deviceYC.length) {
        const yc = deviceYC[index];
        const actualIndex = ycAllYC.findIndex(y => y === yc);
        
        if (confirm(`确定要删除遥测 ${yc.yc_no} - ${yc.yc_name} 吗？`)) {
            if (actualIndex >= 0) {
                API.deleteYC(actualIndex).then(result => {
                    if (result.success) {
                        alert('遥测删除成功');
                        loadYCData();
                    } else {
                        alert('删除失败: ' + result.message);
                    }
                });
            }
        }
    }
}

async function deleteSelectedYC() {
    const checkboxes = document.querySelectorAll('.yc-checkbox:checked');
    if (checkboxes.length === 0) {
        alert('请先勾选要删除的遥测');
        return;
    }
    
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    const selectedIndices = [];
    const selectedNames = [];
    
    checkboxes.forEach(checkbox => {
        const index = parseInt(checkbox.dataset.index);
        if (index >= 0 && index < deviceYC.length) {
            const yc = deviceYC[index];
            const actualIndex = ycAllYC.findIndex(y => y === yc);
            if (actualIndex >= 0) {
                selectedIndices.push(actualIndex);
                selectedNames.push(`${yc.yc_no} - ${yc.yc_name}`);
            }
        }
    });
    
    if (selectedIndices.length === 0) {
        alert('未找到选中的遥测数据');
        return;
    }
    
    if (!confirm(`确定要删除以下 ${selectedIndices.length} 条遥测吗？\n${selectedNames.join('\n')}`)) {
        return;
    }
    
    let successCount = 0;
    let failCount = 0;
    
    for (const actualIndex of selectedIndices) {
        const result = await API.deleteYC(actualIndex);
        if (result.success) {
            successCount++;
        } else {
            failCount++;
        }
    }
    
    alert(`批量删除完成\n成功: ${successCount} 条\n失败: ${failCount} 条`);
    loadYCData();
}

function addYC() {
    console.log('Add YC, selected device:', selectedYCDeviceNo);
    if (!selectedYCDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    let maxYCNo = 0;
    if (deviceYC.length > 0) {
        maxYCNo = Math.max(...deviceYC.map(yc => yc.yc_no));
    }
    const newYCNo = maxYCNo + 1;
    const newYCIndex = (selectedYCDeviceNo << 16) | newYCNo;
    
    console.log('New YC no:', newYCNo, 'YC index:', newYCIndex);
    
    currentEditingYC = null;
    showYCDialog('添加遥测', null, selectedYCDeviceNo, newYCNo, newYCIndex);
}

function showYCDialog(title, data, defaultDeviceNo = null, defaultYCNo = null, defaultYCIndex = null) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    const deviceNo = data ? data.device_no : defaultDeviceNo;
    
    let ycNoValue = '';
    if (data) {
        ycNoValue = data.yc_no;
    } else if (defaultYCNo !== null) {
        ycNoValue = defaultYCNo;
    }
    
    let ycIndexValue = '';
    if (data && data.yc_index !== undefined) {
        ycIndexValue = data.yc_index;
    } else if (defaultYCIndex !== null) {
        ycIndexValue = defaultYCIndex;
    }
    
    dialogBody.innerHTML = `
        <div class="form-row">
            <div class="form-field">
                <label>遥测号 *</label>
                <input type="number" id="editYCNo" value="${ycNoValue}" ${data ? 'readonly' : ''} required>
            </div>
            <div class="form-field">
                <label>遥测索引</label>
                <input type="number" id="editYCIndex" value="${ycIndexValue}" readonly title="高16位为设备号，低16位为遥测号">
            </div>
        </div>
        <div class="form-field">
            <label>所属设备</label>
            <select id="editYCDeviceNo">
                ${ycAllDevices.map(d => `
                    <option value="${d.device_no}" ${deviceNo === d.device_no ? 'selected' : ''}>
                        ${d.device_name} (${d.device_no})
                    </option>
                `).join('')}
            </select>
        </div>
        <div class="form-field">
            <label>遥测名称 *</label>
            <input type="text" id="editYCName" value="${data ? data.yc_name : `遥测${ycNoValue}`}" required>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>单位</label>
                <input type="text" id="editYCUnit" value="${data ? (data.unit || data.yc_weight || '') : '无'}">
            </div>
            <div class="form-field">
                <label>比例系数</label>
                <input type="number" step="0.001" id="editYCScale" value="${data && data.scale !== undefined ? data.scale : 1}">
            </div>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>死区</label>
                <input type="number" step="0.0001" id="editYCThreshod" value="${data && data.threshod !== undefined ? data.threshod : 0.0015}">
            </div>
            <div class="form-field">
                <label>值类型</label>
                <input type="text" id="editYCValueType" value="${data ? (data.value_type || '') : 'FLOAT'}">
            </div>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>上限遥信号</label>
                <input type="number" id="editYCUplimitYxNo" value="${data && data.uplimit_yx_no !== undefined ? data.uplimit_yx_no : 0}">
            </div>
            <div class="form-field">
                <label>下限遥信号</label>
                <input type="number" id="editYCLowlimitYxNo" value="${data && data.lowlimit_yx_no !== undefined ? data.lowlimit_yx_no : 0}">
            </div>
            <div class="form-field">
                <label>定值号</label>
                <input type="number" id="editYCParamNo" value="${data && data.param_no !== undefined ? data.param_no : 0}">
            </div>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>上限</label>
                <input type="number" id="editYCMax" value="${data && data.up_limit !== undefined ? data.up_limit : ''}">
            </div>
            <div class="form-field">
                <label>下限</label>
                <input type="number" id="editYCMin" value="${data && data.low_limit !== undefined ? data.low_limit : ''}">
            </div>
        </div>
    `;
    
    dialog.style.display = 'flex';
    document.getElementById('saveBtn').style.display = 'block';
    document.getElementById('saveBtn').onclick = saveYC;
    document.getElementById('cancelBtn').onclick = closeYCDialog;
}

function closeYCDialog() {
    document.getElementById('editDialog').style.display = 'none';
    currentEditingYC = null;
}

async function saveYC() {
    const ycNo = parseInt(document.getElementById('editYCNo').value);
    const deviceNo = parseInt(document.getElementById('editYCDeviceNo').value);
    const ycIndex = (deviceNo << 16) | ycNo;
    
    const ycData = {
        yc_no: ycNo,
        yc_index: ycIndex,
        device_no: deviceNo,
        yc_name: document.getElementById('editYCName').value || `遥测${ycNo}`,
        yc_weight: document.getElementById('editYCUnit').value || '无',
        scale: parseFloat(document.getElementById('editYCScale').value) || 1,
        threshod: parseFloat(document.getElementById('editYCThreshod').value) || 0.0015,
        value_type: document.getElementById('editYCValueType').value || 'FLOAT',
        uplimit_yx_no: parseInt(document.getElementById('editYCUplimitYxNo').value) || 0,
        lowlimit_yx_no: parseInt(document.getElementById('editYCLowlimitYxNo').value) || 0,
        param_no: parseInt(document.getElementById('editYCParamNo').value) || 0,
        up_limit: parseFloat(document.getElementById('editYCMax').value) || 100,
        low_limit: parseFloat(document.getElementById('editYCMin').value) || 0,
        fresh_tick: 0
    };
    
    if (!ycData.yc_name) {
        alert('请填写遥测名称');
        return;
    }
    
    try {
        let result;
        if (currentEditingYC) {
            const index = ycAllYC.findIndex(y => y === currentEditingYC);
            result = await API.updateYC(index, ycData);
        } else {
            result = await API.createYC(ycData);
        }
        
        if (result.success) {
            alert(currentEditingYC ? '遥测更新成功' : '遥测创建成功');
            closeYCDialog();
            loadYCData();
            if (selectedYCDeviceNo) {
                loadDeviceYC(selectedYCDeviceNo);
            }
        } else {
            alert('保存失败: ' + result.message);
        }
    } catch (error) {
        console.error('Save YC error:', error);
        alert('保存遥测失败');
    }
}

// 勾选、复制、粘贴功能
function toggleSelectAllYC(checked) {
    const checkboxes = document.querySelectorAll('.yc-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = checked;
    });
}

function getSelectedYC() {
    if (!selectedYCDeviceNo) {
        return [];
    }
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    const checkboxes = document.querySelectorAll('.yc-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        const index = parseInt(cb.getAttribute('data-index'));
        if (index >= 0 && index < deviceYC.length) {
            selected.push(deviceYC[index]);
        }
    });
    return selected;
}

function copyYC() {
    if (!selectedYCDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    const selected = getSelectedYC();
    if (selected.length === 0) {
        alert('请先勾选要复制的遥测');
        return;
    }
    ycClipboard = JSON.parse(JSON.stringify(selected));
    console.log('Copied', ycClipboard.length, 'YC items to clipboard');
    alert('已复制 ' + ycClipboard.length + ' 条遥测');
}

async function pasteYC() {
    if (!selectedYCDeviceNo) {
        alert('请先从左侧选择目标设备');
        return;
    }
    if (!ycClipboard || ycClipboard.length === 0) {
        alert('剪贴板为空，请先复制遥测');
        return;
    }
    
    const deviceYC = ycAllYC.filter(yc => yc.device_no === selectedYCDeviceNo);
    const existingYCNos = deviceYC.map(yc => yc.yc_no);
    
    const duplicateYCNos = [];
    ycClipboard.forEach(yc => {
        if (existingYCNos.includes(yc.yc_no)) {
            duplicateYCNos.push(yc.yc_no);
        }
    });
    
    if (duplicateYCNos.length > 0) {
        alert('粘贴失败：当前设备已存在遥测号 ' + duplicateYCNos.join(', ') + '，与粘贴的遥测号重复');
        return;
    }
    
    if (!confirm('确定要粘贴 ' + ycClipboard.length + ' 条遥测到当前设备吗？')) {
        return;
    }
    
    try {
        let successCount = 0;
        for (let i = 0; i < ycClipboard.length; i++) {
            const yc = ycClipboard[i];
            const newYC = {
                yc_no: yc.yc_no,
                yc_index: (selectedYCDeviceNo << 16) | yc.yc_no,
                device_no: selectedYCDeviceNo,
                yc_name: yc.yc_name,
                yc_weight: yc.yc_weight || yc.unit,
                scale: yc.scale || 1,
                threshod: yc.threshod || 0.0015,
                value_type: yc.value_type || '',
                uplimit_yx_no: yc.uplimit_yx_no || 0,
                lowlimit_yx_no: yc.lowlimit_yx_no || 0,
                param_no: yc.param_no || 0,
                up_limit: yc.up_limit || yc.max_value || 100,
                low_limit: yc.low_limit || yc.min_value || 0,
                fresh_tick: 0
            };
            
            const result = await API.createYC(newYC);
            if (result.success) {
                successCount++;
            } else {
                console.error('Paste YC failed for yc_no:', yc.yc_no, result.message);
            }
        }
        
        alert('粘贴完成，成功 ' + successCount + ' 条，失败 ' + (ycClipboard.length - successCount) + ' 条');
        await loadYCData();
        
        // 刷新遥测显示
        loadDeviceYC(selectedYCDeviceNo);
    } catch (error) {
        console.error('Paste YC error:', error);
        alert('粘贴遥测失败');
    }
}

document.addEventListener('DOMContentLoaded', function() {
    const addYCBtn = document.getElementById('addYCBtn');
    if (addYCBtn) {
        addYCBtn.addEventListener('click', addYC);
    }
    
    const copyYCBtn = document.getElementById('copyYCBtn');
    if (copyYCBtn) {
        copyYCBtn.addEventListener('click', copyYC);
    }
    
    const pasteYCBtn = document.getElementById('pasteYCBtn');
    if (pasteYCBtn) {
        pasteYCBtn.addEventListener('click', pasteYC);
    }
    
    const deleteSelectedYCBtn = document.getElementById('deleteSelectedYCBtn');
    if (deleteSelectedYCBtn) {
        deleteSelectedYCBtn.addEventListener('click', deleteSelectedYC);
    }
});

function connectYCWebSocket() {
    if (ycWebSocket) {
        ycWebSocket.close();
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    ycWebSocket = new WebSocket(wsUrl);

    ycWebSocket.onopen = function() {
        console.log('YC WebSocket connection established');
        ycWebSocketReconnectDelay = 3000;
    };

    ycWebSocket.onmessage = function(event) {
        if (event.data instanceof Blob) {
            const reader = new FileReader();
            reader.onload = function() {
                const buffer = new Uint8Array(reader.result);
                handleYCBinaryData(buffer);
            };
            reader.readAsArrayBuffer(event.data);
        }
    };

    ycWebSocket.onclose = function(event) {
        console.log('YC WebSocket connection closed, code:', event.code, 'reason:', event.reason);
        if (!ycWebSocketManualClose) {
            scheduleYCReconnect();
        }
    };

    ycWebSocket.onerror = function(error) {
        console.error('YC WebSocket error:', error);
        if (!ycWebSocketManualClose) {
            scheduleYCReconnect();
        }
    };
}

function scheduleYCReconnect() {
    if (ycWebSocketReconnectTimer) {
        clearTimeout(ycWebSocketReconnectTimer);
    }
    console.log('YC WebSocket reconnecting in', ycWebSocketReconnectDelay, 'ms');
    ycWebSocketReconnectTimer = setTimeout(function() {
        connectYCWebSocket();
        ycWebSocketReconnectDelay = Math.min(ycWebSocketReconnectDelay * 2, 30000);
    }, ycWebSocketReconnectDelay);
}

function closeYCWebSocket() {
    ycWebSocketManualClose = true;
    if (ycWebSocketReconnectTimer) {
        clearTimeout(ycWebSocketReconnectTimer);
    }
    if (ycWebSocket) {
        ycWebSocket.close();
    }
}

function handleYCBinaryData(buffer) {
    if (buffer.length < 11 || buffer[0] !== 0x58) {
        return;
    }

    const deviceNo = (buffer[1] << 8) | buffer[2];
    const ycNo = (buffer[3] << 8) | buffer[4];
    
    const dataView = new DataView(buffer.buffer, buffer.byteOffset, buffer.byteLength);
    const value = dataView.getFloat32(5, false);

    const ycIndex = ycAllYC.findIndex(yc => yc.device_no === deviceNo && yc.yc_no === ycNo);
    
    if (ycIndex !== -1) {
        ycAllYC[ycIndex].yc_value = parseFloat(value.toFixed(4));
        ycAllYC[ycIndex].fresh_tick = Math.floor(Date.now() / 1000);
        
        if (selectedYCDeviceNo === deviceNo) {
            loadDeviceYC(selectedYCDeviceNo);
        }
    }
}

window.loadYCData = loadYCData;
window.renderYCDeviceTree = renderYCDeviceTree;
window.toggleYCChannel = toggleYCChannel;
window.selectYCDevice = selectYCDevice;
window.editYCByIndex = editYCByIndex;
window.deleteYCByIndex = deleteYCByIndex;
window.addYC = addYC;
window.toggleSelectAllYC = toggleSelectAllYC;
window.copyYC = copyYC;
window.pasteYC = pasteYC;

document.addEventListener('DOMContentLoaded', function() {
    connectYCWebSocket();
});
