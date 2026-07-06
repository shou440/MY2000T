// 遥测转发管理JS
console.log('transyc.js loaded successfully - v1.1');

let transycAllTransyx = [];
let transycAllChannels = [];
let transycAllDevices = [];
let transycAllYC = [];
let selectedTransycDeviceNo = null;
let transycExpandedChannels = {};
let transycClipboard = [];
let currentEditingTransyc = null;
let transycDialogSelectedDeviceNo = null;
let transycDialogExpandedChannels = {};

let transycWebSocket = null;
let transycWebSocketReconnectTimer = null;
let transycWebSocketReconnectDelay = 3000;
let transycWebSocketManualClose = false;

function connectTransycWebSocket() {
    if (transycWebSocket) {
        transycWebSocket.close();
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    transycWebSocket = new WebSocket(wsUrl);

    transycWebSocket.onopen = function() {
        console.log('Transyc WebSocket connection established');
        transycWebSocketReconnectDelay = 3000;
    };

    transycWebSocket.onmessage = function(event) {
        if (event.data instanceof Blob) {
            const reader = new FileReader();
            reader.onload = function() {
                const buffer = new Uint8Array(reader.result);
                if (buffer.length >= 2 && buffer[0] === 0x54 && buffer[1] === 0x43) {
                    handleTransYCBinaryData(buffer);
                } else if (buffer.length >= 1 && buffer[0] === 0x58) {
                    handleTransycYCBinaryData(buffer);
                }
            };
            reader.readAsArrayBuffer(event.data);
        }
    };

    transycWebSocket.onclose = function(event) {
        console.log('Transyc WebSocket connection closed, code:', event.code, 'reason:', event.reason);
        if (!transycWebSocketManualClose) {
            scheduleTransycReconnect();
        }
    };

    transycWebSocket.onerror = function(error) {
        console.error('Transyc WebSocket error:', error);
        if (!transycWebSocketManualClose) {
            scheduleTransycReconnect();
        }
    };
}

function scheduleTransycReconnect() {
    if (transycWebSocketReconnectTimer) {
        clearTimeout(transycWebSocketReconnectTimer);
    }
    console.log('Transyc WebSocket reconnecting in', transycWebSocketReconnectDelay, 'ms');
    transycWebSocketReconnectTimer = setTimeout(function() {
        connectTransycWebSocket();
        transycWebSocketReconnectDelay = Math.min(transycWebSocketReconnectDelay * 2, 30000);
    }, transycWebSocketReconnectDelay);
}

function closeTransycWebSocket() {
    transycWebSocketManualClose = true;
    if (transycWebSocketReconnectTimer) {
        clearTimeout(transycWebSocketReconnectTimer);
    }
    if (transycWebSocket) {
        transycWebSocket.close();
    }
}

function handleTransYCUpdate(gatewayNo, transNo, ycValue, needUpload, valueValid) {
    if (!transycAllTransyx || transycAllTransyx.length === 0) {
        return;
    }
    
    const transycIndex = transycAllTransyx.findIndex(t => 
        t.gateway_no === gatewayNo && t.trans_no === transNo
    );
    
    if (transycIndex !== -1) {
        transycAllTransyx[transycIndex].yc_value = ycValue;
        transycAllTransyx[transycIndex].need_upload = needUpload;
        transycAllTransyx[transycIndex].value_valid = valueValid;
        
        window.transycAllTransyx = transycAllTransyx;
        
        if (selectedTransycDeviceNo === gatewayNo) {
            updateTransycTableRow(transycIndex);
        }
    }
}

function handleTransYCBinaryData(buffer) {
    if (buffer.length < 13 || buffer[0] !== 0x54 || buffer[1] !== 0x43) {
        return;
    }
    
    const gatewayNo = (buffer[2] << 8) | buffer[3];
    const transNo = (buffer[4] << 8) | buffer[5];
    
    const ycValueBuffer = new Float32Array(new Uint8Array([buffer[6], buffer[7], buffer[8], buffer[9]]).buffer);
    const ycValue = ycValueBuffer[0];
    
    const needUpload = buffer[10] === 1;
    const valueValid = buffer[11] === 1;
    
    handleTransYCUpdate(gatewayNo, transNo, ycValue, needUpload, valueValid);
}

function handleTransycYCBinaryData(buffer) {
    if (buffer.length < 11 || buffer[0] !== 0x58) {
        return;
    }
    
    const deviceNo = (buffer[1] << 8) | buffer[2];
    const ycNo = (buffer[3] << 8) | buffer[4];
    
    const ycValueBuffer = new Float32Array(new Uint8Array([buffer[5], buffer[6], buffer[7], buffer[8]]).buffer);
    const ycValue = ycValueBuffer[0];
    
    if (!transycAllTransyx || transycAllTransyx.length === 0) {
        return;
    }
    
    transycAllTransyx.forEach((transyc, index) => {
        if (transyc.device_no === deviceNo && transyc.yc_no === ycNo) {
            transyc.yc_value = ycValue;
            transyc.value_valid = true;
            
            window.transycAllTransyx = transycAllTransyx;
            
            if (selectedTransycDeviceNo === transyc.gateway_no) {
                updateTransycTableRow(index);
            }
        }
    });
}

function updateTransycTableRow(index) {
    const tbody = document.getElementById('transycTableBody');
    if (!tbody) return;
    
    const deviceTransyc = transycAllTransyx.filter(t => t.gateway_no === selectedTransycDeviceNo);
    const localIndex = deviceTransyc.findIndex(t => t === transycAllTransyx[index]);
    
    if (localIndex !== -1) {
        const transyc = deviceTransyc[localIndex];
        const row = tbody.children[localIndex];
        
        if (row) {
            const valueCell = row.children[7];
            if (valueCell) {
                valueCell.textContent = transyc.yc_value !== undefined ? transyc.yc_value.toFixed(4) : '-';
                valueCell.style.backgroundColor = '#ffffcc';
                setTimeout(() => {
                    valueCell.style.backgroundColor = '';
                }, 500);
            }
            
            const validCell = row.children[9];
            if (validCell) {
                validCell.textContent = transyc.value_valid ? '是' : '否';
            }
        }
    }
}

async function loadTransycData() {
    console.log('loadTransycData called - v1.0');
    try {
        const [transyxResult, channelsResult, devicesResult, ycResult] = await Promise.all([
            API.getTransYC(),
            API.getChannels(),
            API.getDevices(),
            API.getYC()
        ]);
        
        if (transyxResult.success) {
            transycAllTransyx = transyxResult.data || [];
            console.log('Transyc loaded:', transycAllTransyx.length);
        } else {
            console.error('加载遥测转发数据失败:', transyxResult.message);
            transycAllTransyx = [];
        }
        
        if (channelsResult.success) {
            transycAllChannels = channelsResult.data || [];
            console.log('Transyc Channels loaded:', transycAllChannels.length);
        } else {
            console.error('加载通道数据失败:', channelsResult.message);
            transycAllChannels = [];
        }
        
        if (devicesResult.success) {
            transycAllDevices = devicesResult.data || [];
            console.log('Transyc Devices loaded:', transycAllDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            transycAllDevices = [];
        }
        
        if (ycResult.success) {
            transycAllYC = ycResult.data || [];
            console.log('Transyc YC loaded:', transycAllYC.length);
        } else {
            console.error('加载遥测数据失败:', ycResult.message);
            transycAllYC = [];
        }
        
        renderTransycDeviceTree();
        
    } catch (error) {
        console.error('Load Transyc error:', error);
    }
}

function renderTransycDeviceTree() {
    console.log('renderTransycDeviceTree called');
    const treeContainer = document.getElementById('transycDeviceTree');
    
    if (!treeContainer) {
        console.error('transycDeviceTree element NOT FOUND');
        return;
    }
    
    if (!transycAllChannels || transycAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    transycAllChannels.forEach(channel => {
        const channelDevices = transycAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = transycExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleTransycChannel(${channel.channel_no})" style="padding: 4px 6px; font-size: 12px;">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}" style="font-size: 10px;">▶</span>
                    <span style="font-size: 11px;">[C]</span>
                    <span style="font-size: 12px;">通道${channel.channel_no} - ${channel.channel_name}</span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="transycDeviceList-${channel.channel_no}" style="margin-left: 10px;">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = selectedTransycDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectTransycDevice(${device.device_no})" 
                         id="transycDeviceItem-${device.device_no}"
                         style="padding: 3px 6px; font-size: 11px; cursor: pointer;">
                        <span style="font-size: 10px;">[D]</span>
                        <span>${device.device_name} (${device.device_no})</span>
                    </div>
                `;
            });
        } else {
            treeHtml += '<div style="padding: 3px 6px; font-size: 11px; color: #999;">暂无设备</div>';
        }
        
        treeHtml += '</div></div>';
    });
    
    treeContainer.innerHTML = treeHtml;
    console.log('Transyc Device tree rendered');
}

function toggleTransycChannel(channelNo) {
    transycExpandedChannels[channelNo] = !transycExpandedChannels[channelNo];
    renderTransycDeviceTree();
}

function selectTransycDevice(deviceNo) {
    console.log('Loading Transyc for device:', deviceNo);
    selectedTransycDeviceNo = deviceNo;
    renderTransycDeviceTree();
    loadDeviceTransyc(deviceNo);
}

function loadDeviceTransyc(deviceNo) {
    const device = transycAllDevices.find(d => d.device_no === deviceNo);
    const deviceName = device ? device.device_name : `设备${deviceNo}`;
    
    document.getElementById('selectedTransycDeviceInfo').textContent = `${deviceName} - 转发遥测`;
    
    const deviceTransyx = transycAllTransyx.filter(t => t.gateway_no === deviceNo);
    console.log('Device Transyc count:', deviceTransyx.length);
    
    renderTransycTable(deviceTransyx);
}

function renderTransycTable(data) {
    console.log('Rendering Transyc table, count:', data.length);
    const tbody = document.getElementById('transycTableBody');
    
    if (!data || data.length === 0) {
        tbody.innerHTML = '<tr><td colspan="11" style="text-align: center; padding: 20px; color: #999;">暂无数据</td></tr>';
        return;
    }
    
    let html = '';
    data.forEach((transyc, index) => {
        const sourceDevice = transycAllDevices.find(d => d.device_no === transyc.device_no);
        const sourceYC = transycAllYC.find(yc => yc.device_no === transyc.device_no && yc.yc_no === transyc.yc_no);
        
        html += `
            <tr>
                <td><input type="checkbox" class="transyc-checkbox" data-index="${transycAllTransyx.indexOf(transyc)}"></td>
                <td>${transyc.trans_no}</td>
                <td>${sourceDevice ? sourceDevice.device_name : '-'}</td>
                <td>${transyc.device_no}</td>
                <td>${sourceYC ? sourceYC.yc_name : '-'}</td>
                <td>${transyc.yc_no}</td>
                <td>${transyc.coefficient || 1}</td>
                <td>${transyc.yc_value !== undefined ? transyc.yc_value.toFixed(4) : '-'}</td>
                <td>${transyc.need_upload ? '是' : '否'}</td>
                <td>${transyc.value_valid ? '是' : '否'}</td>
                <td>
                    <button class="btn-small btn-primary" onclick="editTransycByIndex(${transycAllTransyx.indexOf(transyc)})">编辑</button>
                    <button class="btn-small btn-delete" onclick="deleteTransycByIndex(${transycAllTransyx.indexOf(transyc)})">删除</button>
                </td>
            </tr>
        `;
    });
    
    tbody.innerHTML = html;
}

function toggleSelectAllTransyc(checked) {
    const checkboxes = document.querySelectorAll('.transyc-checkbox');
    checkboxes.forEach(cb => cb.checked = checked);
}

function getSelectedTransyc() {
    const checkboxes = document.querySelectorAll('.transyc-checkbox:checked');
    return Array.from(checkboxes).map(cb => transycAllTransyx[parseInt(cb.getAttribute('data-index'))]);
}

function copyTransyc() {
    const selected = getSelectedTransyc();
    if (selected.length === 0) {
        alert('请先勾选要复制的转发遥测');
        return;
    }
    transycClipboard = selected;
    alert(`已复制 ${selected.length} 条转发遥测到剪贴板`);
}

async function pasteTransyc() {
    if (transycClipboard.length === 0) {
        alert('剪贴板为空，请先复制');
        return;
    }
    
    if (!selectedTransycDeviceNo) {
        alert('请先选择目标设备');
        return;
    }
    
    const gatewayNo = selectedTransycDeviceNo;
    const existingTransyc = transycAllTransyx.filter(t => t.gateway_no === gatewayNo);
    const existingTransNos = existingTransyc.map(t => t.trans_no);
    
    const duplicateTrans = [];
    transycClipboard.forEach(t => {
        if (existingTransNos.includes(t.trans_no)) {
            duplicateTrans.push(t.trans_no);
        }
    });
    
    if (duplicateTrans.length > 0) {
        alert('以下转发点号已存在，无法粘贴：' + duplicateTrans.join(', '));
        return;
    }
    
    let maxTransNo = 0;
    if (existingTransyc.length > 0) {
        maxTransNo = Math.max(...existingTransyc.map(t => t.trans_no));
    }
    
    let successCount = 0;
    for (const t of transycClipboard) {
        const newTransNo = ++maxTransNo;
        const newTransyc = {
            gateway_no: gatewayNo,
            trans_no: newTransNo,
            device_no: t.device_no,
            yc_no: t.yc_no,
            coefficient: t.coefficient || 1,
            yc_value: t.yc_value || 0,
            need_upload: false,
            value_valid: t.value_valid || false
        };
        
        try {
            const result = await API.createTransYC(newTransyc);
            if (result.success) {
                successCount++;
            }
        } catch (error) {
            console.error('Paste Transyc error:', error);
        }
    }
    
    alert(`粘贴成功：${successCount} 条`);
    
    await loadTransycData();
    if (selectedTransycDeviceNo) {
        loadDeviceTransyc(selectedTransycDeviceNo);
    }
}

function addTransyc() {
    if (!selectedTransycDeviceNo) {
        alert('请先选择目标设备');
        return;
    }
    
    currentEditingTransyc = null;
    showTransycDialog('添加转发');
}

function showTransycDialog(title, data) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    if (data) {
        const gatewayNo = data.gateway_no;
        const sourceDeviceNo = data.device_no;
        const sourceDeviceYC = sourceDeviceNo ? transycAllYC.filter(yc => yc.device_no === sourceDeviceNo) : [];
        
        dialogBody.innerHTML = `
            <div class="form-field">
                <label>转发设备号 *</label>
                <select id="editTransycGatewayNo" required>
                    ${transycAllDevices.map(d => `
                        <option value="${d.device_no}" ${gatewayNo === d.device_no ? 'selected' : ''}>
                            ${d.device_name} (${d.device_no})
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>转发点号 *</label>
                <input type="number" id="editTransycNo" value="${data.trans_no}" readonly required>
            </div>
            <div class="form-field">
                <label>源设备 *</label>
                <select id="editTransycSourceDevice" onchange="updateSourceYCList()" required>
                    ${transycAllDevices.map(d => `
                        <option value="${d.device_no}" ${sourceDeviceNo === d.device_no ? 'selected' : ''}>
                            ${d.device_name} (${d.device_no})
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>源遥测号 *</label>
                <select id="editTransycSourceYCNo" required>
                    ${sourceDeviceYC.map(yc => `
                        <option value="${yc.yc_no}" ${data.yc_no === yc.yc_no ? 'selected' : ''}>
                            ${yc.yc_no} - ${yc.yc_name}
                        </option>
                    `).join('')}
                </select>
            </div>
            <div class="form-field">
                <label>系数</label>
                <input type="number" id="editTransycCoefficient" value="${data.coefficient || 1}" step="0.01">
            </div>
        `;
        
        dialog.style.display = 'flex';
        
        document.getElementById('saveBtn').style.display = 'block';
        document.getElementById('saveBtn').onclick = saveTransyc;
        document.getElementById('cancelBtn').onclick = closeTransycDialog;
    } else {
        dialogBody.innerHTML = `
            <div style="display: flex; height: 450px;">
                <div style="width: 35%; border-right: 1px solid #e0e0e0;">
                    <div style="padding: 10px; font-weight: bold; border-bottom: 1px solid #e0e0e0;">设备列表</div>
                    <div id="dialogDeviceTree" style="height: calc(100% - 38px); overflow-y: auto; padding: 5px;">
                        加载中...
                    </div>
                </div>
                <div style="flex: 1; display: flex; flex-direction: column;">
                    <div style="padding: 10px; font-weight: bold; border-bottom: 1px solid #e0e0e0; display: flex; justify-content: space-between; align-items: center;">
                        <span>遥测列表</span>
                        <input type="checkbox" id="selectAllDialogYC" onchange="toggleSelectAllDialogYC(this.checked)" style="margin: 0;">全选
                    </div>
                    <div id="dialogYCList" style="flex: 1; overflow-y: auto; padding: 5px;">
                        <div style="padding: 40px; text-align: center; color: #999;">请从左侧选择设备</div>
                    </div>
                </div>
            </div>
            <div style="padding: 10px; border-top: 1px solid #e0e0e0;">
                <label style="margin-right: 15px;">
                    系数：
                    <input type="number" id="dialogCoefficient" value="1" step="0.01" style="width: 80px;">
                </label>
            </div>
        `;
        
        dialog.style.display = 'flex';
        
        const dialogBox = dialog.querySelector('.dialog-box');
        if (dialogBox) {
            dialogBox.style.width = '850px';
            dialogBox.style.maxWidth = '850px';
        }
        
        document.getElementById('saveBtn').style.display = 'block';
        document.getElementById('saveBtn').onclick = saveTransyc;
        document.getElementById('cancelBtn').onclick = closeTransycDialog;
        
        transycDialogSelectedDeviceNo = null;
        transycDialogExpandedChannels = {};
        renderDialogDeviceTree();
    }
}

function renderDialogDeviceTree() {
    const treeContainer = document.getElementById('dialogDeviceTree');
    
    if (!treeContainer) {
        console.error('dialogDeviceTree element NOT FOUND');
        return;
    }
    
    if (!transycAllChannels || transycAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    transycAllChannels.forEach(channel => {
        const channelDevices = transycAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = transycDialogExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleTransycDialogChannel(${channel.channel_no})" style="padding: 4px 6px; font-size: 12px;">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}" style="font-size: 10px;">▶</span>
                    <span style="font-size: 11px;">[C]</span>
                    <span style="font-size: 12px;">通道${channel.channel_no} - ${channel.channel_name}</span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="dialogDeviceList-${channel.channel_no}" style="margin-left: 10px;">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = transycDialogSelectedDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectTransycDialogDevice(${device.device_no})" 
                         id="dialogDeviceItem-${device.device_no}"
                         style="padding: 3px 6px; font-size: 11px; cursor: pointer;">
                        <span style="font-size: 10px;">[D]</span>
                        <span>${device.device_name} (${device.device_no})</span>
                    </div>
                `;
            });
        } else {
            treeHtml += '<div style="padding: 3px 6px; font-size: 11px; color: #999;">暂无设备</div>';
        }
        
        treeHtml += '</div></div>';
    });
    
    treeContainer.innerHTML = treeHtml;
}

function toggleTransycDialogChannel(channelNo) {
    transycDialogExpandedChannels[channelNo] = !transycDialogExpandedChannels[channelNo];
    renderDialogDeviceTree();
}

function selectTransycDialogDevice(deviceNo) {
    transycDialogSelectedDeviceNo = deviceNo;
    renderDialogDeviceTree();
    renderDialogYCList(deviceNo);
}

function renderDialogYCList(deviceNo) {
    const ycList = document.getElementById('dialogYCList');
    if (!ycList) return;
    
    const deviceYC = transycAllYC.filter(yc => yc.device_no === deviceNo);
    
    if (deviceYC.length === 0) {
        ycList.innerHTML = '<div style="padding: 40px; text-align: center; color: #999;">该设备暂无遥测</div>';
        return;
    }
    
    ycList.innerHTML = deviceYC.map(yc => `
        <div style="padding: 4px 8px; display: flex; align-items: center; gap: 8px;">
            <input type="checkbox" class="dialog-yc-checkbox" data-device-no="${yc.device_no}" data-yc-no="${yc.yc_no}">
            <span>${yc.yc_no} - ${yc.yc_name}</span>
        </div>
    `).join('');
}

function toggleSelectAllDialogYC(checked) {
    const checkboxes = document.querySelectorAll('.dialog-yc-checkbox');
    checkboxes.forEach(cb => cb.checked = checked);
}

function getSelectedDialogYC() {
    const checkboxes = document.querySelectorAll('.dialog-yc-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        selected.push({
            device_no: parseInt(cb.getAttribute('data-device-no')),
            yc_no: parseInt(cb.getAttribute('data-yc-no'))
        });
    });
    return selected;
}

function editTransycByIndex(index) {
    currentEditingTransyc = transycAllTransyx[index];
    showTransycDialog('编辑转发', currentEditingTransyc);
}

async function deleteTransycByIndex(index) {
    if (!confirm('确定要删除这条转发配置吗？')) return;
    
    try {
        const result = await API.deleteTransYC(index);
        if (result.success) {
            alert('删除成功');
            await loadTransycData();
            if (selectedTransycDeviceNo) {
                loadDeviceTransyc(selectedTransycDeviceNo);
            }
        } else {
            alert('删除失败: ' + result.message);
        }
    } catch (error) {
        console.error('Delete Transyc error:', error);
        alert('删除失败');
    }
}

function closeTransycDialog() {
    const dialog = document.getElementById('editDialog');
    dialog.style.display = 'none';
    
    const dialogBox = dialog.querySelector('.dialog-box');
    if (dialogBox) {
        dialogBox.style.width = '';
        dialogBox.style.maxWidth = '';
    }
    
    currentEditingTransyc = null;
    transycDialogSelectedDeviceNo = null;
}

function updateSourceYCList() {
    const sourceDeviceNo = parseInt(document.getElementById('editTransycSourceDevice').value);
    const sourceDeviceYC = transycAllYC.filter(yc => yc.device_no === sourceDeviceNo);
    const selectEl = document.getElementById('editTransycSourceYCNo');
    
    if (selectEl) {
        selectEl.innerHTML = sourceDeviceYC.map(yc => `
            <option value="${yc.yc_no}">
                ${yc.yc_no} - ${yc.yc_name}
            </option>
        `).join('');
    }
}

async function saveTransyc() {
    if (currentEditingTransyc) {
        const gatewayNo = parseInt(document.getElementById('editTransycGatewayNo').value);
        const transNo = parseInt(document.getElementById('editTransycNo').value);
        const sourceDeviceNo = parseInt(document.getElementById('editTransycSourceDevice').value);
        const sourceYCNo = parseInt(document.getElementById('editTransycSourceYCNo').value);
        const coefficient = parseFloat(document.getElementById('editTransycCoefficient').value) || 1;
        
        const transycData = {
            gateway_no: gatewayNo,
            trans_no: transNo,
            device_no: sourceDeviceNo,
            yc_no: sourceYCNo,
            coefficient: coefficient,
            yc_value: currentEditingTransyc.yc_value || 0,
            need_upload: currentEditingTransyc.need_upload || false,
            value_valid: currentEditingTransyc.value_valid || false
        };
        
        try {
            const index = transycAllTransyx.findIndex(t => t === currentEditingTransyc);
            const result = await API.updateTransYC(index, transycData);
            
            if (result.success) {
                alert('转发更新成功');
                closeTransycDialog();
                await loadTransycData();
                if (selectedTransycDeviceNo) {
                    loadDeviceTransyc(selectedTransycDeviceNo);
                }
            } else {
                alert('保存失败: ' + result.message);
            }
        } catch (error) {
            console.error('Save Transyc error:', error);
            alert('保存转发失败');
        }
        return;
    }
    
    const selectedYC = getSelectedDialogYC();
    if (selectedYC.length === 0) {
        alert('请先勾选要转发的遥测');
        return;
    }
    
    const coefficient = parseFloat(document.getElementById('dialogCoefficient').value) || 1;
    const gatewayNo = selectedTransycDeviceNo;
    
    const existingTransyc = transycAllTransyx.filter(t => t.gateway_no === gatewayNo);
    const existingKeys = existingTransyc.map(t => `${t.device_no}-${t.yc_no}`);
    
    const duplicateYC = [];
    selectedYC.forEach(yc => {
        const key = `${yc.device_no}-${yc.yc_no}`;
        if (existingKeys.includes(key)) {
            duplicateYC.push(yc);
        }
    });
    
    if (duplicateYC.length > 0) {
        alert('以下遥测已存在转发记录，无法重复添加：\n' + 
              duplicateYC.map(yc => `设备${yc.device_no} - 遥测号${yc.yc_no}`).join('\n'));
        return;
    }
    
    let maxTransNo = 0;
    if (existingTransyc.length > 0) {
        maxTransNo = Math.max(...existingTransyc.map(t => t.trans_no));
    }
    
    let successCount = 0;
    for (const yc of selectedYC) {
        const newTransNo = ++maxTransNo;
        const transycData = {
            gateway_no: gatewayNo,
            trans_no: newTransNo,
            device_no: yc.device_no,
            yc_no: yc.yc_no,
            coefficient: coefficient,
            yc_value: 0,
            need_upload: false,
            value_valid: false
        };
        
        try {
            const result = await API.createTransYC(transycData);
            if (result.success) {
                successCount++;
            } else {
                console.error('Create Transyc failed:', result.message);
            }
        } catch (error) {
            console.error('Create Transyc error:', error);
        }
    }
    
    alert(`添加成功：${successCount} 条`);
    closeTransycDialog();
    
    console.log('After reload - total transyc:', transycAllTransyx.length);
    console.log('Selected device:', selectedTransycDeviceNo);
    
    await loadTransycData();
    
    const newDeviceTransyc = transycAllTransyx.filter(t => t.gateway_no === selectedTransycDeviceNo);
    console.log('Device transyc count after reload:', newDeviceTransyc.length);
    
    if (selectedTransycDeviceNo) {
        loadDeviceTransyc(selectedTransycDeviceNo);
    }
}

// 绑定按钮事件
document.addEventListener('DOMContentLoaded', function() {
    const addTransycBtn = document.getElementById('addTransycBtn');
    if (addTransycBtn) {
        addTransycBtn.addEventListener('click', addTransyc);
    }
    
    const copyTransycBtn = document.getElementById('copyTransycBtn');
    if (copyTransycBtn) {
        copyTransycBtn.addEventListener('click', copyTransyc);
    }
    
    const pasteTransycBtn = document.getElementById('pasteTransycBtn');
    if (pasteTransycBtn) {
        pasteTransycBtn.addEventListener('click', pasteTransyc);
    }
    
    connectTransycWebSocket();
});

// 导出全局函数
window.loadTransycData = loadTransycData;
window.renderTransycDeviceTree = renderTransycDeviceTree;
window.toggleTransycChannel = toggleTransycChannel;
window.selectTransycDevice = selectTransycDevice;
window.editTransycByIndex = editTransycByIndex;
window.deleteTransycByIndex = deleteTransycByIndex;
window.addTransyc = addTransyc;
window.toggleSelectAllTransyc = toggleSelectAllTransyc;
window.copyTransyc = copyTransyc;
window.pasteTransyc = pasteTransyc;
window.updateSourceYCList = updateSourceYCList;
window.toggleTransycDialogChannel = toggleTransycDialogChannel;
window.selectTransycDialogDevice = selectTransycDialogDevice;
window.toggleSelectAllDialogYC = toggleSelectAllDialogYC;
window.connectTransycWebSocket = connectTransycWebSocket;
window.handleTransYCBinaryData = handleTransYCBinaryData;
window.handleTransycYCBinaryData = handleTransycYCBinaryData;
window.updateTransycTableRow = updateTransycTableRow;
