// 数据管理 - Excel导入导出和备份管理

console.log('data-manage.js loaded successfully - v1.0');

// 数据类型配置 - 包含所有字段
const DATA_TYPE_CONFIG = {
    channels: {
        name: '通道',
        sheetName: '通道',
        headers: [
            { key: 'channel_no', label: '通道号' },
            { key: 'channel_name', label: '通道名称' },
            { key: 'channel_type', label: '通道类型' },
            { key: 'source_ip', label: '源IP' },
            { key: 'source_port', label: '源端口' },
            { key: 'dest_ip', label: '目的IP' },
            { key: 'dest_port', label: '目的端口' },
            { key: 'com_port', label: '串口' },
            { key: 'port_baud', label: '波特率' },
            { key: 'com_parity', label: '校验位' },
            { key: 'start_bits', label: '起始位' },
            { key: 'stop_bits', label: '停止位' },
            { key: 'com_param', label: '串口参数' },
            { key: 'time_out', label: '超时时间' },
            { key: 'check_gap', label: '检查间隔' },
            { key: 'is_valid', label: '是否有效' }
        ]
    },
    devices: {
        name: '设备',
        sheetName: '设备',
        headers: [
            { key: 'device_no', label: '设备号' },
            { key: 'device_name', label: '设备名称' },
            { key: 'channel_no', label: '所属通道' },
            { key: 'device_type', label: '设备类型' },
            { key: 'device_addr', label: '设备地址' },
            { key: 'protocal', label: '通讯规约' },
            { key: 'gather_no', label: '采集器号' },
            { key: 'lua_file', label: 'Lua文件' },
            { key: 'source_ip', label: '源IP' },
            { key: 'source_port', label: '源端口' },
            { key: 'dest_ip', label: '目的IP' },
            { key: 'dest_port', label: '目的端口' },
            { key: 'com_port', label: '串口' },
            { key: 'port_baud', label: '波特率' },
            { key: 'com_parity', label: '校验位' },
            { key: 'start_bits', label: '起始位' },
            { key: 'stop_bits', label: '停止位' },
            { key: 'com_param', label: '串口参数' },
            { key: 'time_out', label: '超时时间' },
            { key: 'check_gap', label: '检查间隔' },
            { key: 'is_valid', label: '是否有效' }
        ]
    },
    yx: {
        name: '遥信',
        sheetName: '遥信',
        headers: [
            { key: 'yx_index', label: '遥信索引' },
            { key: 'device_no', label: '设备号' },
            { key: 'yx_no', label: '遥信号' },
            { key: 'yx_name', label: '遥信名称' },
            { key: 'yx_addr', label: '遥信地址' },
            { key: 'yx_type', label: '遥信类型' },
            { key: 'value0_desc', label: '0值描述' },
            { key: 'value1_desc', label: '1值描述' },
            { key: 'value0_dec', label: '0值说明' },
            { key: 'value1_dec', label: '1值说明' },
            { key: 'value_map', label: '值映射' },
            { key: 'is_reserve', label: '是否取反' },
            { key: 'is_valid', label: '是否有效' },
            { key: 'soe_flag', label: 'SOE标志' },
            { key: 'value', label: '当前值' },
            { key: 'fresh_tick', label: '刷新时间' }
        ]
    },
    yc: {
        name: '遥测',
        sheetName: '遥测',
        headers: [
            { key: 'yc_index', label: '遥测索引' },
            { key: 'device_no', label: '设备号' },
            { key: 'yc_no', label: '遥测号' },
            { key: 'yc_name', label: '遥测名称' },
            { key: 'scale', label: '缩放比例' },
            { key: 'unit', label: '单位' },
            { key: 'yc_weight', label: '权重' },
            { key: 'value_type', label: '值类型' },
            { key: 'yc_value', label: '遥测值' },
            { key: 'threshod', label: '死区' },
            { key: 'up_limit', label: '上限' },
            { key: 'low_limit', label: '下限' },
            { key: 'uplimit_yx_no', label: '上限遥信号' },
            { key: 'lowlimit_yx_no', label: '下限遥信号' },
            { key: 'param_no', label: '参数号' },
            { key: 'is_valid', label: '是否有效' },
            { key: 'fresh_tick', label: '刷新时间' }
        ]
    },
    yk: {
        name: '遥控',
        sheetName: '遥控',
        headers: [
            { key: 'yk_index', label: '遥控索引' },
            { key: 'device_no', label: '设备号' },
            { key: 'yk_no', label: '遥控号' },
            { key: 'yk_name', label: '遥控名称' },
            { key: 'yk_addr', label: '遥控地址' },
            { key: 'yk_type', label: '遥控类型' },
            { key: 'yx_no', label: '关联遥信号' },
            { key: 'yx_value', label: '遥信值' },
            { key: 'current_value', label: '当前值' },
            { key: 'sel_timeout', label: '选择超时' },
            { key: 'commit_timeout', label: '执行超时' },
            { key: 'need_sel', label: '需要选择' }
        ]
    },
    transyx: {
        name: '遥信转发',
        sheetName: '遥信转发',
        headers: [
            { key: 'gateway_no', label: '转发设备号' },
            { key: 'trans_no', label: '转发点号' },
            { key: 'device_no', label: '源设备号' },
            { key: 'yx_no', label: '源遥信号' },
            { key: 'is_reserve', label: '是否取反' },
            { key: 'yx_value', label: '转发值' },
            { key: 'need_upload', label: '需要上送' },
            { key: 'value_valid', label: '值有效' }
        ]
    },
    transyc: {
        name: '遥测转发',
        sheetName: '遥测转发',
        headers: [
            { key: 'gateway_no', label: '转发设备号' },
            { key: 'trans_no', label: '转发点号' },
            { key: 'device_no', label: '源设备号' },
            { key: 'yc_no', label: '源遥测号' },
            { key: 'scale', label: '系数' },
            { key: 'coefficient', label: '系数值' },
            { key: 'yc_value', label: '转发值' },
            { key: 'need_upload', label: '需要上送' },
            { key: 'value_valid', label: '值有效' }
        ]
    }
};

// 导出Excel
async function exportExcel(type) {
    try {
        const result = await API.exportData(type);
        if (!result.success) {
            alert('导出失败: ' + result.message);
            return;
        }
        
        const config = DATA_TYPE_CONFIG[type];
        if (!config) {
            alert('不支持的数据类型');
            return;
        }
        
        const data = result.data || [];
        
        const excelData = data.map(item => {
            const row = {};
            config.headers.forEach(header => {
                let value = item[header.key];
                if (value === undefined || value === null) {
                    value = '';
                }
                if (typeof value === 'boolean') {
                    value = value ? '是' : '否';
                }
                row[header.label] = value;
            });
            return row;
        });
        
        const wb = XLSX.utils.book_new();
        const ws = XLSX.utils.json_to_sheet(excelData);
        XLSX.utils.book_append_sheet(wb, ws, config.sheetName);
        
        const fileName = `${config.name}_${new Date().toISOString().slice(0, 10)}.xlsx`;
        XLSX.writeFile(wb, fileName);
        
        console.log('Export success:', fileName);
    } catch (error) {
        console.error('Export error:', error);
        alert('导出失败: ' + error.message);
    }
}

// 导出全部数据到一个Excel文件（多个Sheet）
async function exportAllExcel() {
    try {
        const types = Object.keys(DATA_TYPE_CONFIG);
        const wb = XLSX.utils.book_new();
        
        for (const type of types) {
            const result = await API.exportData(type);
            if (result.success && result.data && result.data.length > 0) {
                const config = DATA_TYPE_CONFIG[type];
                const data = result.data;
                
                const excelData = data.map(item => {
                    const row = {};
                    config.headers.forEach(header => {
                        let value = item[header.key];
                        if (value === undefined || value === null) {
                            value = '';
                        }
                        if (typeof value === 'boolean') {
                            value = value ? '是' : '否';
                        }
                        row[header.label] = value;
                    });
                    return row;
                });
                
                const ws = XLSX.utils.json_to_sheet(excelData);
                XLSX.utils.book_append_sheet(wb, ws, config.sheetName);
            }
        }
        
        const fileName = `系统数据_${new Date().toISOString().slice(0, 10)}.xlsx`;
        XLSX.writeFile(wb, fileName);
        
        console.log('Export all success');
    } catch (error) {
        console.error('Export all error:', error);
        alert('导出失败: ' + error.message);
    }
}

// 导入Excel（从一个文件导入所有Sheet）
async function importExcel(file) {
    try {
        const reader = new FileReader();
        
        reader.onload = async function(e) {
            try {
                const data = new Uint8Array(e.target.result);
                const workbook = XLSX.read(data, { type: 'array' });
                const sheetNames = workbook.SheetNames;
                
                if (!sheetNames || sheetNames.length === 0) {
                    alert('Excel文件中没有数据');
                    return;
                }
                
                let totalImported = 0;
                let totalBackups = [];
                let failedTypes = [];
                
                for (const sheetName of sheetNames) {
                    const type = Object.keys(DATA_TYPE_CONFIG).find(
                        key => DATA_TYPE_CONFIG[key].sheetName === sheetName
                    );
                    
                    if (!type) {
                        console.log(`Skipping unknown sheet: ${sheetName}`);
                        continue;
                    }
                    
                    const config = DATA_TYPE_CONFIG[type];
                    const worksheet = workbook.Sheets[sheetName];
                    const jsonData = XLSX.utils.sheet_to_json(worksheet);
                    
                    if (!jsonData || jsonData.length === 0) {
                        console.log(`Sheet ${sheetName} is empty`);
                        continue;
                    }
                    
                    const convertedData = jsonData.map(row => {
                        const item = {};
                        config.headers.forEach(header => {
                            let value = row[header.label];
                            if (value !== undefined && value !== null) {
                                if (typeof value === 'string') {
                                    value = value.trim();
                                    if (value === '是') {
                                        item[header.key] = true;
                                    } else if (value === '否') {
                                        item[header.key] = false;
                                    } else if (!isNaN(value) && value !== '') {
                                        const numValue = Number(value);
                                        if (Number.isInteger(numValue)) {
                                            item[header.key] = numValue;
                                        } else {
                                            item[header.key] = numValue;
                                        }
                                    } else {
                                        item[header.key] = value;
                                    }
                                } else {
                                    item[header.key] = value;
                                }
                            }
                        });
                        return item;
                    });
                    
                    try {
                        const result = await API.importData(type, convertedData);
                        if (result.success) {
                            totalImported += result.count;
                            if (result.backup) {
                                totalBackups.push(result.backup);
                            }
                            console.log(`Imported ${result.count} ${config.name}`);
                        } else {
                            failedTypes.push(`${config.name}: ${result.message}`);
                        }
                    } catch (error) {
                        failedTypes.push(`${config.name}: ${error.message}`);
                    }
                }
                
                let message = `导入完成！\n成功导入 ${totalImported} 条数据`;
                if (totalBackups.length > 0) {
                    message += `\n备份文件: ${totalBackups.join(', ')}`;
                }
                if (failedTypes.length > 0) {
                    message += `\n失败项:\n${failedTypes.join('\n')}`;
                }
                alert(message);
                
                loadBackupList();
            } catch (error) {
                console.error('Parse Excel error:', error);
                alert('解析Excel文件失败: ' + error.message);
            }
        };
        
        reader.readAsArrayBuffer(file);
    } catch (error) {
        console.error('Import error:', error);
        alert('导入失败: ' + error.message);
    }
}

// 加载备份列表
async function loadBackupList() {
    try {
        const result = await API.getBackupList();
        const tbody = document.getElementById('backupTableBody');
        
        if (!tbody) return;
        
        if (!result.success) {
            tbody.innerHTML = '<tr><td colspan="4" style="text-align: center; padding: 20px; color: #999;">加载失败</td></tr>';
            return;
        }
        
        const backups = result.data || [];
        
        if (backups.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" style="text-align: center; padding: 20px; color: #999;">暂无备份</td></tr>';
            return;
        }
        
        tbody.innerHTML = backups.map(backup => `
            <tr>
                <td>${backup.name}</td>
                <td>${formatFileSize(backup.size)}</td>
                <td>${formatBackupTime(backup.time)}</td>
                <td>
                    <button class="btn-small btn-primary" onclick="restoreBackup('${backup.name}')">恢复</button>
                    <button class="btn-small btn-delete" onclick="deleteBackup('${backup.name}')">删除</button>
                </td>
            </tr>
        `).join('');
    } catch (error) {
        console.error('Load backup list error:', error);
    }
}

// 恢复备份
async function restoreBackup(backupName) {
    if (!confirm(`确定要从备份恢复数据吗？\n备份文件: ${backupName}\n恢复前会自动备份当前数据。`)) {
        return;
    }
    
    try {
        const result = await API.restoreBackup(backupName);
        if (result.success) {
            alert('恢复成功！');
            loadBackupList();
        } else {
            alert('恢复失败: ' + result.message);
        }
    } catch (error) {
        console.error('Restore backup error:', error);
        alert('恢复失败: ' + error.message);
    }
}

// 删除备份
async function deleteBackup(backupName) {
    if (!confirm(`确定要删除备份文件吗？\n${backupName}`)) {
        return;
    }
    
    try {
        const result = await API.deleteBackup(backupName);
        if (result.success) {
            alert('删除成功');
            loadBackupList();
        } else {
            alert('删除失败: ' + result.message);
        }
    } catch (error) {
        console.error('Delete backup error:', error);
        alert('删除失败: ' + error.message);
    }
}

// 格式化文件大小
function formatFileSize(bytes) {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(2) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
}

// 格式化备份时间
function formatBackupTime(timeStr) {
    const date = new Date(timeStr);
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    const h = String(date.getHours()).padStart(2, '0');
    const min = String(date.getMinutes()).padStart(2, '0');
    const s = String(date.getSeconds()).padStart(2, '0');
    return `${y}-${m}-${d} ${h}:${min}:${s}`;
}

// 数据管理页面初始化
function initDataManagePage() {
    loadBackupList();
    
    // 绑定文件导入事件
    const importFile = document.getElementById('importFile');
    if (importFile) {
        importFile.addEventListener('change', function(e) {
            const file = e.target.files[0];
            if (file) {
                importExcel(file);
            }
            e.target.value = '';
        });
    }
}

window.exportExcel = exportExcel;
window.exportAllExcel = exportAllExcel;
window.importExcel = importExcel;
window.loadBackupList = loadBackupList;
window.restoreBackup = restoreBackup;
window.deleteBackup = deleteBackup;
window.initDataManagePage = initDataManagePage;
