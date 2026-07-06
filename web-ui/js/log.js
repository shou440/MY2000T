let logWebSocket = null;
let logWebSocketReconnectTimer = null;
let logWebSocketReconnectDelay = 3000;
let logWebSocketManualClose = false;
let autoScrollEnabled = true;
let logPaused = false;
let bufferedLogs = [];
let allLogs = [];
let currentFilter = '';

function initLogPage() {
    const logContent = document.getElementById('logContent');
    if (logContent) {
        logContent.innerHTML = '<div class="log-loading">正在连接日志服务...</div>';
    }
    
    loadChannelsForDebug();
    connectLogWebSocket();
}

// 加载通道列表用于调试选择
async function loadChannelsForDebug() {
    try {
        const result = await API.getChannels();
        if (result.success && result.data) {
            const select = document.getElementById('debugChannelSelect');
            if (select) {
                result.data.forEach(channel => {
                    const option = document.createElement('option');
                    option.value = channel.channel_no;
                    option.textContent = `通道 ${channel.channel_no} - ${channel.channel_name}`;
                    select.appendChild(option);
                });
            }
        }
    } catch (error) {
        console.error('Load channels for debug error:', error);
    }
}

// 启动/停止调试
async function startDebug() {
    const select = document.getElementById('debugChannelSelect');
    const channelNo = parseInt(select.value);
    
    try {
        const result = await API.setDebugChannel(channelNo);
        if (result.success) {
            const statusText = channelNo === 0 ? '已关闭调试' : `已启动通道 ${channelNo} 的调试`;
            alert(statusText);
            addLogEntry({
                time: new Date().toLocaleString(),
                message: `[系统] ${statusText}`
            });
        } else {
            alert('操作失败: ' + result.message);
        }
    } catch (error) {
        console.error('Start debug error:', error);
        alert('操作失败: ' + error.message);
    }
}

function connectLogWebSocket() {
    if (logWebSocket) {
        logWebSocket.close();
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    logWebSocket = new WebSocket(wsUrl);

    logWebSocket.onopen = function() {
        console.log('Log WebSocket connection established');
        logWebSocketReconnectDelay = 3000;
        const logContent = document.getElementById('logContent');
        if (logContent) {
            logContent.innerHTML = '';
        }
    };

    logWebSocket.onmessage = function(event) {
        if (event.data instanceof Blob) {
            const reader = new FileReader();
            reader.onload = function() {
                try {
                    const jsonStr = new TextDecoder('utf-8').decode(reader.result);
                    const data = JSON.parse(jsonStr);
                    if (data.type === 'log') {
                        addLogEntry(data.data);
                    }
                } catch (e) {
                    // 忽略二进制数据（遥信/遥测数据）
                }
            };
            reader.readAsArrayBuffer(event.data);
        } else {
            try {
                const data = JSON.parse(event.data);
                if (data.type === 'log') {
                    addLogEntry(data.data);
                }
            } catch (e) {
                // 忽略非JSON消息
            }
        }
    };

    logWebSocket.onclose = function(event) {
        console.log('Log WebSocket connection closed, code:', event.code, 'reason:', event.reason);
        if (!logWebSocketManualClose) {
            scheduleLogReconnect();
        }
    };

    logWebSocket.onerror = function(error) {
        console.error('Log WebSocket error:', error);
        if (!logWebSocketManualClose) {
            scheduleLogReconnect();
        }
    };
}

function scheduleLogReconnect() {
    if (logWebSocketReconnectTimer) {
        clearTimeout(logWebSocketReconnectTimer);
    }
    console.log('Log WebSocket reconnecting in', logWebSocketReconnectDelay, 'ms');
    logWebSocketReconnectTimer = setTimeout(function() {
        connectLogWebSocket();
        logWebSocketReconnectDelay = Math.min(logWebSocketReconnectDelay * 2, 30000);
    }, logWebSocketReconnectDelay);
}

function closeLogWebSocket() {
    logWebSocketManualClose = true;
    if (logWebSocketReconnectTimer) {
        clearTimeout(logWebSocketReconnectTimer);
    }
    if (logWebSocket) {
        logWebSocket.close();
    }
}

function addLogEntry(logData) {
    allLogs.push(logData);

    if (logPaused) {
        bufferedLogs.push(logData);
        return;
    }

    if (!matchesFilter(logData)) {
        return;
    }

    const logContent = document.getElementById('logContent');
    if (!logContent) return;

    const entry = document.createElement('div');
    entry.className = 'log-entry';
    
    const timeSpan = document.createElement('span');
    timeSpan.className = 'log-time';
    timeSpan.textContent = logData.time || new Date().toLocaleString();
    
    const msgSpan = document.createElement('span');
    msgSpan.className = 'log-message';
    msgSpan.textContent = logData.message;
    
    entry.appendChild(timeSpan);
    entry.appendChild(msgSpan);
    
    logContent.appendChild(entry);

    logContent.scrollTop = logContent.scrollHeight;
}

function matchesFilter(logData) {
    if (!currentFilter || currentFilter.trim() === '') {
        return true;
    }
    
    const keywords = currentFilter.split(',').map(k => k.trim()).filter(k => k.length > 0);
    if (keywords.length === 0) {
        return true;
    }
    
    const msg = logData.message.toLowerCase();
    let includeMatch = false;
    let excludeMatch = false;
    
    keywords.forEach(keyword => {
        const isExclude = keyword.startsWith('!');
        const cleanKeyword = isExclude ? keyword.substring(1).toLowerCase() : keyword.toLowerCase();
        
        if (isExclude) {
            if (msg.includes(cleanKeyword)) {
                excludeMatch = true;
            }
        } else {
            if (msg.includes(cleanKeyword)) {
                includeMatch = true;
            }
        }
    });
    
    if (excludeMatch) {
        return false;
    }
    
    if (keywords.some(k => !k.startsWith('!'))) {
        return includeMatch;
    }
    
    return true;
}

function applyLogFilter() {
    const input = document.getElementById('logFilterInput');
    currentFilter = input.value || '';
    renderFilteredLogs();
}

function clearLogFilter() {
    const input = document.getElementById('logFilterInput');
    input.value = '';
    currentFilter = '';
    renderFilteredLogs();
}

function renderFilteredLogs() {
    const logContent = document.getElementById('logContent');
    if (!logContent) return;

    logContent.innerHTML = '';
    
    const filtered = allLogs.filter(matchesFilter);
    
    filtered.forEach(logData => {
        const entry = document.createElement('div');
        entry.className = 'log-entry';
        
        const timeSpan = document.createElement('span');
        timeSpan.className = 'log-time';
        timeSpan.textContent = logData.time || new Date().toLocaleString();
        
        const msgSpan = document.createElement('span');
        msgSpan.className = 'log-message';
        msgSpan.textContent = logData.message;
        
        entry.appendChild(timeSpan);
        entry.appendChild(msgSpan);
        
        logContent.appendChild(entry);
    });

    logContent.scrollTop = logContent.scrollHeight;
}

function toggleLogPause() {
    const btn = document.getElementById('pauseLogBtn');
    
    if (!logPaused) {
        addLogEntry({
            time: new Date().toLocaleString(),
            message: '[系统] 日志显示已暂停，新日志将在恢复后显示'
        });
        logPaused = true;
        btn.textContent = '▶ 继续显示';
    } else {
        logPaused = false;
        btn.textContent = '⏸ 暂停显示';
        
        const count = bufferedLogs.length;
        bufferedLogs = [];
        
        addLogEntry({
            time: new Date().toLocaleString(),
            message: count > 0 ? `[系统] 日志显示已恢复，共显示 ${count} 条缓存日志` : '[系统] 日志显示已恢复'
        });
    }
}

function clearLog() {
    allLogs = [];
    bufferedLogs = [];
    renderFilteredLogs();
}

function scrollToBottom() {
    const logContent = document.getElementById('logContent');
    if (logContent) {
        logContent.scrollTop = logContent.scrollHeight;
    }
}