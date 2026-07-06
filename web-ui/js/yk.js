// 遥控管理JavaScript
console.log('yk.js loaded successfully - v1.0');

let currentEditingYK = null;
let ykAllYK = [];
let ykAllChannels = [];
let ykAllDevices = [];
let selectedYKDeviceNo = null;
let ykExpandedChannels = {};
let ykClipboard = [];

async function loadYKData() {
    console.log('loadYKData called - v1.0');
    try {
        const [ykResult, channelsResult, devicesResult] = await Promise.all([
            API.getYK(),
            API.getChannels(),
            API.getDevices()
        ]);
        
        if (ykResult.success) {
            ykAllYK = ykResult.data || [];
            console.log('YK loaded:', ykAllYK.length);
        } else {
            console.error('加载遥控数据失败:', ykResult.message);
            ykAllYK = [];
        }
        
        if (channelsResult.success) {
            ykAllChannels = channelsResult.data || [];
            console.log('YK Channels loaded:', ykAllChannels.length);
        } else {
            console.error('加载通道数据失败:', channelsResult.message);
            ykAllChannels = [];
        }
        
        if (devicesResult.success) {
            ykAllDevices = devicesResult.data || [];
            console.log('YK Devices loaded:', ykAllDevices.length);
        } else {
            console.error('加载设备数据失败:', devicesResult.message);
            ykAllDevices = [];
        }
        
        renderYKDeviceTree();
        
    } catch (error) {
        console.error('Load YK error:', error);
    }
}

function renderYKDeviceTree() {
    console.log('renderYKDeviceTree called');
    const treeContainer = document.getElementById('ykDeviceTree');
    
    if (!treeContainer) {
        console.error('ykDeviceTree element NOT FOUND');
        return;
    }
    
    if (!ykAllChannels || ykAllChannels.length === 0) {
        treeContainer.innerHTML = '<div style="padding: 20px; text-align: center; color: #999;">暂无通道数据</div>';
        return;
    }
    
    let treeHtml = '';
    
    ykAllChannels.forEach(channel => {
        const channelDevices = ykAllDevices.filter(d => d.channel_no === channel.channel_no);
        const isExpanded = ykExpandedChannels[channel.channel_no] !== false;
        
        treeHtml += `
            <div class="tree-channel">
                <div class="tree-channel-header" onclick="toggleYKChannel(${channel.channel_no})">
                    <span class="tree-toggle ${isExpanded ? 'expanded' : ''}">▶</span>
                    <span class="tree-icon channel-icon">[C]</span>
                    <span class="tree-label" title="通道${channel.channel_no} - ${channel.channel_name}">
                        通道${channel.channel_no} - ${channel.channel_name}
                    </span>
                </div>
                <div class="tree-device-list ${isExpanded ? 'expanded' : ''}" id="ykDeviceList-${channel.channel_no}">
        `;
        
        if (channelDevices.length > 0) {
            channelDevices.forEach(device => {
                const isSelected = selectedYKDeviceNo === device.device_no;
                treeHtml += `
                    <div class="tree-device-item ${isSelected ? 'selected' : ''}" 
                         onclick="selectYKDevice(${device.device_no})" 
                         id="ykDeviceItem-${device.device_no}">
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
    console.log('YK Device tree rendered');
}

function toggleYKChannel(channelNo) {
    ykExpandedChannels[channelNo] = ykExpandedChannels[channelNo] === false ? true : false;
    
    const deviceList = document.getElementById(`ykDeviceList-${channelNo}`);
    const toggleIcon = document.querySelector(`#ykDeviceList-${channelNo}`).previousElementSibling.querySelector('.tree-toggle');
    
    if (ykExpandedChannels[channelNo]) {
        deviceList.classList.add('expanded');
        toggleIcon.classList.add('expanded');
    } else {
        deviceList.classList.remove('expanded');
        toggleIcon.classList.remove('expanded');
    }
}

function selectYKDevice(deviceNo) {
    console.log('Select YK device:', deviceNo);
    selectedYKDeviceNo = deviceNo;
    
    document.querySelectorAll('#ykDeviceTree .tree-device-item').forEach(item => {
        item.classList.remove('selected');
    });
    
    const selectedItem = document.getElementById(`ykDeviceItem-${deviceNo}`);
    if (selectedItem) {
        selectedItem.classList.add('selected');
    }
    
    const device = ykAllDevices.find(d => d.device_no === deviceNo);
    const deviceInfo = document.getElementById('selectedYKDeviceInfo');
    if (deviceInfo && device) {
        deviceInfo.textContent = `当前设备: ${device.device_name} (设备号: ${device.device_no})`;
    }
    
    loadDeviceYK(deviceNo);
}

function loadDeviceYK(deviceNo) {
    console.log('Loading YK for device:', deviceNo);
    const deviceYK = ykAllYK.filter(yk => yk.device_no === deviceNo);
    console.log('Device YK count:', deviceYK.length);
    renderYKTable(deviceYK);
}

function renderYKTable(ykList) {
    console.log('Rendering YK table, count:', ykList.length);
    const tbody = document.getElementById('ykTableBody');
    const selectAllCheckbox = document.getElementById('selectAllYK');
    
    if (!tbody) {
        console.error('ykTableBody not found');
        return;
    }
    
    tbody.innerHTML = '';
    
    if (selectAllCheckbox) {
        selectAllCheckbox.checked = false;
    }
    
    if (!ykList || ykList.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" style="text-align: center; padding: 40px; color: #999;">该设备暂无遥控数据</td></tr>';
        return;
    }
    
    ykList.forEach((yk, index) => {
        const row = document.createElement('tr');
        row.innerHTML = `
            <td style="text-align: center;">
                <input type="checkbox" class="yk-checkbox" data-index="${index}">
            </td>
            <td>${yk.yk_no}</td>
            <td>${yk.yk_name}</td>
            <td>${yk.yk_type === 0 ? '单点遥控' : '双点遥控'}</td>
            <td>${yk.yx_no || '-'}</td>
            <td>
                <button class="btn-small btn-primary" onclick="editYKByIndex(${index})">编辑</button>
                <button class="btn-small btn-secondary" onclick="executeYKByIndex(${index})">执行</button>
                <button class="btn-small btn-delete" onclick="deleteYKByIndex(${index})">删除</button>
            </td>
        `;
        tbody.appendChild(row);
    });
}

function editYKByIndex(index) {
    console.log('Edit YK by index:', index);
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    if (index >= 0 && index < deviceYK.length) {
        const yk = deviceYK[index];
        currentEditingYK = yk;
        showYKDialog('编辑遥控', yk);
    }
}

function deleteYKByIndex(index) {
    console.log('Delete YK by index:', index);
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    if (index >= 0 && index < deviceYK.length) {
        const yk = deviceYK[index];
        const actualIndex = ykAllYK.findIndex(y => y === yk);
        
        if (confirm(`确定要删除遥控 ${yk.yk_no} - ${yk.yk_name} 吗？`)) {
            if (actualIndex >= 0) {
                API.deleteYK(actualIndex).then(result => {
                    if (result.success) {
                        alert('遥控删除成功');
                        loadYKData();
                    } else {
                        alert('删除失败: ' + result.message);
                    }
                });
            }
        }
    }
}

function executeYKByIndex(index) {
    console.log('Execute YK by index:', index);
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    if (index >= 0 && index < deviceYK.length) {
        const yk = deviceYK[index];
        if (confirm(`确定要执行遥控 ${yk.yk_no} - ${yk.yk_name} 吗？`)) {
            API.executeYK(yk.yk_index || yk.yk_no).then(result => {
                if (result.success) {
                    alert('遥控执行成功');
                    loadYKData();
                } else {
                    alert('执行失败: ' + result.message);
                }
            });
        }
    }
}

function addYK() {
    console.log('Add YK, selected device:', selectedYKDeviceNo);
    if (!selectedYKDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    let maxYKNo = 0;
    if (deviceYK.length > 0) {
        maxYKNo = Math.max(...deviceYK.map(yk => yk.yk_no));
    }
    const newYKNo = maxYKNo + 1;
    
    console.log('New YK no:', newYKNo);
    
    currentEditingYK = null;
    showYKDialog('添加遥控', null, selectedYKDeviceNo, newYKNo);
}

function showYKDialog(title, data, defaultDeviceNo = null, defaultYKNo = null) {
    const dialog = document.getElementById('editDialog');
    const dialogTitle = document.getElementById('dialogTitle');
    const dialogBody = document.getElementById('dialogBody');
    
    dialogTitle.textContent = title;
    
    const deviceNo = data ? data.device_no : defaultDeviceNo;
    
    let ykNoValue = '';
    if (data) {
        ykNoValue = data.yk_no;
    } else if (defaultYKNo !== null) {
        ykNoValue = defaultYKNo;
    }
    
    dialogBody.innerHTML = `
        <div class="form-field">
            <label>遥控号 *</label>
            <input type="number" id="editYKNo" value="${ykNoValue}" ${data ? 'readonly' : ''} required>
        </div>
        <div class="form-field">
            <label>所属设备</label>
            <select id="editYKDeviceNo">
                ${ykAllDevices.map(d => `
                    <option value="${d.device_no}" ${deviceNo === d.device_no ? 'selected' : ''}>
                        ${d.device_name} (${d.device_no})
                    </option>
                `).join('')}
            </select>
        </div>
        <div class="form-field">
            <label>遥控名称 *</label>
            <input type="text" id="editYKName" value="${data ? data.yk_name : ''}" required>
        </div>
        <div class="form-row">
            <div class="form-field">
                <label>遥控地址</label>
                <input type="number" id="editYKAddr" value="${data ? data.yk_addr : 0}">
            </div>
            <div class="form-field">
                <label>遥控类型</label>
                <select id="editYKType">
                    <option value="0" ${data && data.yk_type === 0 ? 'selected' : ''}>单点遥控</option>
                    <option value="1" ${data && data.yk_type === 1 ? 'selected' : ''}>双点遥控</option>
                </select>
            </div>
        </div>
        <div class="form-field">
            <label>关联遥信号</label>
            <input type="number" id="editYKYxNo" value="${data && data.yx_no ? data.yx_no : ''}" placeholder="可选">
        </div>
    `;
    
    dialog.style.display = 'flex';
    document.getElementById('saveBtn').style.display = 'block';
    document.getElementById('saveBtn').onclick = saveYK;
    document.getElementById('cancelBtn').onclick = closeYKDialog;
}

function closeYKDialog() {
    document.getElementById('editDialog').style.display = 'none';
    currentEditingYK = null;
}

async function saveYK() {
    const ykNo = parseInt(document.getElementById('editYKNo').value);
    const deviceNo = parseInt(document.getElementById('editYKDeviceNo').value);
    const yxNo = document.getElementById('editYKYxNo').value ? parseInt(document.getElementById('editYKYxNo').value) : null;
    
    const ykData = {
        yk_no: ykNo,
        yk_index: (deviceNo << 16) | ykNo,
        device_no: deviceNo,
        yk_name: document.getElementById('editYKName').value,
        yk_addr: parseInt(document.getElementById('editYKAddr').value),
        yk_type: parseInt(document.getElementById('editYKType').value),
        yx_no: yxNo,
        current_value: 0
    };
    
    if (!ykData.yk_name) {
        alert('请填写遥控名称');
        return;
    }
    
    try {
        let result;
        if (currentEditingYK) {
            const index = ykAllYK.findIndex(y => y === currentEditingYK);
            result = await API.updateYK(index, ykData);
        } else {
            result = await API.createYK(ykData);
        }
        
        if (result.success) {
            alert(currentEditingYK ? '遥控更新成功' : '遥控创建成功');
            closeYKDialog();
            await loadYKData();
            // 刷新当前设备的遥控显示
            if (selectedYKDeviceNo) {
                loadDeviceYK(selectedYKDeviceNo);
            }
        } else {
            alert('保存失败: ' + result.message);
        }
    } catch (error) {
        console.error('Save YK error:', error);
        alert('保存遥控失败');
    }
}

// 勾选、复制、粘贴功能
function toggleSelectAllYK(checked) {
    const checkboxes = document.querySelectorAll('.yk-checkbox');
    checkboxes.forEach(cb => {
        cb.checked = checked;
    });
}

function getSelectedYK() {
    if (!selectedYKDeviceNo) {
        return [];
    }
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    const checkboxes = document.querySelectorAll('.yk-checkbox:checked');
    const selected = [];
    checkboxes.forEach(cb => {
        const index = parseInt(cb.getAttribute('data-index'));
        if (index >= 0 && index < deviceYK.length) {
            selected.push(deviceYK[index]);
        }
    });
    return selected;
}

function copyYK() {
    if (!selectedYKDeviceNo) {
        alert('请先从左侧选择设备');
        return;
    }
    const selected = getSelectedYK();
    if (selected.length === 0) {
        alert('请先勾选要复制的遥控');
        return;
    }
    ykClipboard = JSON.parse(JSON.stringify(selected));
    console.log('Copied', ykClipboard.length, 'YK items to clipboard');
    alert('已复制 ' + ykClipboard.length + ' 条遥控');
}

async function pasteYK() {
    if (!selectedYKDeviceNo) {
        alert('请先从左侧选择目标设备');
        return;
    }
    if (!ykClipboard || ykClipboard.length === 0) {
        alert('剪贴板为空，请先复制遥控');
        return;
    }
    
    const deviceYK = ykAllYK.filter(yk => yk.device_no === selectedYKDeviceNo);
    const existingYKNos = deviceYK.map(yk => yk.yk_no);
    
    const duplicateYKNos = [];
    ykClipboard.forEach(yk => {
        if (existingYKNos.includes(yk.yk_no)) {
            duplicateYKNos.push(yk.yk_no);
        }
    });
    
    if (duplicateYKNos.length > 0) {
        alert('粘贴失败：当前设备已存在遥控号 ' + duplicateYKNos.join(', ') + '，与粘贴的遥控号重复');
        return;
    }
    
    if (!confirm('确定要粘贴 ' + ykClipboard.length + ' 条遥控到当前设备吗？')) {
        return;
    }
    
    try {
        let successCount = 0;
        for (let i = 0; i < ykClipboard.length; i++) {
            const yk = ykClipboard[i];
            const newYK = {
                yk_no: yk.yk_no,
                yk_index: (selectedYKDeviceNo << 16) | yk.yk_no,
                device_no: selectedYKDeviceNo,
                yk_name: yk.yk_name,
                yk_addr: yk.yk_addr,
                yk_type: yk.yk_type,
                yx_no: yk.yx_no,
                current_value: 0
            };
            
            const result = await API.createYK(newYK);
            if (result.success) {
                successCount++;
            } else {
                console.error('Paste YK failed for yk_no:', yk.yk_no, result.message);
            }
        }
        
        alert('粘贴完成，成功 ' + successCount + ' 条，失败 ' + (ykClipboard.length - successCount) + ' 条');
        await loadYKData();
        
        // 刷新遥控显示
        loadDeviceYK(selectedYKDeviceNo);
    } catch (error) {
        console.error('Paste YK error:', error);
        alert('粘贴遥控失败');
    }
}

document.addEventListener('DOMContentLoaded', function() {
    const addYKBtn = document.getElementById('addYKBtn');
    if (addYKBtn) {
        addYKBtn.addEventListener('click', addYK);
    }
    
    const copyYKBtn = document.getElementById('copyYKBtn');
    if (copyYKBtn) {
        copyYKBtn.addEventListener('click', copyYK);
    }
    
    const pasteYKBtn = document.getElementById('pasteYKBtn');
    if (pasteYKBtn) {
        pasteYKBtn.addEventListener('click', pasteYK);
    }
});

window.loadYKData = loadYKData;
window.renderYKDeviceTree = renderYKDeviceTree;
window.toggleYKChannel = toggleYKChannel;
window.selectYKDevice = selectYKDevice;
window.editYKByIndex = editYKByIndex;
window.deleteYKByIndex = deleteYKByIndex;
window.executeYKByIndex = executeYKByIndex;
window.addYK = addYK;
window.toggleSelectAllYK = toggleSelectAllYK;
window.copyYK = copyYK;
window.pasteYK = pasteYK;
