package myeletric.manage;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.log.MyLog;
import org.joda.time.DateTime;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

/**
 * 实时数据推送器
 * 将Java端的遥信、遥测数据推送到Web服务器
 */
public class RealtimePublisher {
    private static RealtimePublisher sinTon = null;
    
    private String webServerUrl = "http://localhost:3000";
    private ScheduledExecutorService scheduler;
    private boolean running = false;
    private HttpServer debugServer;
    
    // 推送间隔（毫秒）
    private static final long PUSH_INTERVAL = 1000;
    
    public static RealtimePublisher getSinTon() {
        if (sinTon == null) {
            sinTon = new RealtimePublisher();
        }
        return sinTon;
    }
    
    /**
     * 启动实时数据推送
     * @param webServerUrl Web服务器地址
     */
    public void start(String webServerUrl) {
        if (running) {
            MyLog.getSinTon().log("RealtimePublisher already running");
            return;
        }
        
        this.webServerUrl = webServerUrl;
        scheduler = Executors.newSingleThreadScheduledExecutor();
        
        // 定时推送数据
        scheduler.scheduleAtFixedRate(() -> {
            try {
                pushRealtimeData();
            } catch (Exception e) {
                MyLog.getSinTon().log("RealtimePublisher push error: " + e.getMessage());
            }
        }, 0, PUSH_INTERVAL, TimeUnit.MILLISECONDS);
        
        running = true;
        MyLog.getSinTon().log("RealtimePublisher started, server: " + webServerUrl);
        
        startDebugServer();
    }
    
    /**
     * 启动调试命令HTTP服务器
     */
    private void startDebugServer() {
        try {
            debugServer = HttpServer.create(new InetSocketAddress(5009), 0);
            
            // 设置调试通道
            debugServer.createContext("/debug/set", exchange -> {
                String response = "OK";
                try {
                    java.io.InputStream is = exchange.getRequestBody();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int len;
                    while ((len = is.read(buf)) != -1) {
                        baos.write(buf, 0, len);
                    }
                    String bodyStr = new String(baos.toByteArray(), "UTF-8");
                    
                    JSONObject json = JSONObject.parseObject(bodyStr);
                    int channelNo = json.getIntValue("channel_no");
                    
                    MyLog.getSinTon().setDebug(channelNo);
                    MyLog.getSinTon().log("Debug channel set to: " + channelNo);
                    
                    response = "{\"success\":true,\"channel_no\":" + channelNo + "}";
                } catch (Exception e) {
                    MyLog.getSinTon().log("Debug server error: " + e.getMessage());
                    response = "{\"success\":false,\"message\":\"" + e.getMessage() + "\"}";
                }
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.getBytes().length);
                exchange.getResponseBody().write(response.getBytes());
                exchange.getResponseBody().close();
            });
            
            // 遥信置数
            debugServer.createContext("/api/yx/set", exchange -> {
                String response = "{\"success\":false,\"message\":\"Unknown error\"}";
                try {
                    MyLog.getSinTon().log("收到遥信置数请求");
                    
                    java.io.InputStream is = exchange.getRequestBody();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int len;
                    while ((len = is.read(buf)) != -1) {
                        baos.write(buf, 0, len);
                    }
                    String bodyStr = new String(baos.toByteArray(), "UTF-8");
                    MyLog.getSinTon().log("请求内容: " + bodyStr);
                    
                    JSONObject json = JSONObject.parseObject(bodyStr);
                    int deviceNo = json.getIntValue("device_no");
                    int yxNo = json.getIntValue("yx_no");
                    int value = json.getIntValue("value");
                    MyLog.getSinTon().log("解析参数: deviceNo=" + deviceNo + ", yxNo=" + yxNo + ", value=" + value);
                    
                    // 调用MyYXContainer的setYXValue方法
                    myeletric.device.yx.MyYXContainer.getSinTon().setYXValue(deviceNo, yxNo, value);
                    MyLog.getSinTon().log("setYXValue调用完成");
                    
                    response = "{\"success\":true,\"message\":\"置数成功\"}";
                } catch (Exception e) {
                    MyLog.getSinTon().log("遥信置数异常: " + e.getMessage());
                    response = "{\"success\":false,\"message\":\"" + e.getMessage().replace("\"", "'") + "\"}";
                }
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.getBytes().length);
                exchange.getResponseBody().write(response.getBytes());
                exchange.getResponseBody().close();
            });
            
            debugServer.start();
            MyLog.getSinTon().log("Debug HTTP server started on port 5009");
        } catch (Exception e) {
            MyLog.getSinTon().log("Failed to start debug server: " + e.getMessage());
        }
    }
    
    /**
     * 停止推送
     */
    public void stop() {
        if (!running) {
            return;
        }
        
        running = false;
        if (scheduler != null) {
            scheduler.shutdown();
            scheduler = null;
        }
        MyLog.getSinTon().log("RealtimePublisher stopped");
    }
    
    /**
     * 推送实时遥信数据
     */
    public void pushYXData(int deviceNo, int yxNo, int value) {
        try {
            JSONObject data = new JSONObject();
            data.put("device_no", deviceNo);
            data.put("yx_no", yxNo);
            data.put("value", value);
            
            sendPostRequest("/api/realtime/yx", data);
        } catch (Exception e) {
            // 静默处理
        }
    }
    
    /**
     * 推送实时遥测数据
     */
    public void pushYCData(int deviceNo, int ycNo, float value) {
        try {
            JSONObject data = new JSONObject();
            data.put("device_no", deviceNo);
            data.put("yc_no", ycNo);
            data.put("value", value);
            
            sendPostRequest("/api/realtime/yc", data);
        } catch (Exception e) {
            MyLog.getSinTon().log("Push YC data error: " + e.getMessage());
        }
    }
    
    /**
     * 推送实时转发遥信数据
     */
    public void pushTransYXData(int gatewayNo, int transNo, int yxValue) {
        try {
            JSONObject data = new JSONObject();
            data.put("gateway_no", gatewayNo);
            data.put("trans_no", transNo);
            data.put("yx_value", yxValue);
            
            sendPostRequest("/api/realtime/transyx", data);
        } catch (Exception e) {
            MyLog.getSinTon().log("Push TransYX data error: " + e.getMessage());
        }
    }
    
    /**
     * 推送日志消息到Web服务器
     */
    public void pushLog(String logMessage) {
        try {
            JSONObject data = new JSONObject();
            data.put("message", logMessage);
            data.put("time", DateTime.now().toString("yyyy/MM/dd HH:mm:ss"));
            
            sendPostRequest("/api/realtime/log", data);
        } catch (Exception e) {
            // 静默处理，避免日志推送失败导致递归调用
        }
    }
    
    /**
     * 发送调试命令到Java程序
     * @param channelNo 通道号，0表示关闭调试
     */
    public void sendDebugCommand(int channelNo) {
        try {
            JSONObject data = new JSONObject();
            data.put("channel_no", channelNo);
            
            sendPostRequest("/api/debug/set", data);
        } catch (Exception e) {
            // 静默处理
        }
    }
    
    /**
     * 推送所有实时数据
     * 批量推送遥信、遥测、转发遥信、转发遥测数据
     */
    private void pushRealtimeData() {
        try {
            // 批量推送遥信数据
            List<myeletric.device.yx.MyYX> allYX = myeletric.device.yx.MyYXContainer.getSinTon().getAllYX();
            if (allYX != null && allYX.size() > 0) {
                JSONArray yxArray = new JSONArray();
                for (myeletric.device.yx.MyYX yx : allYX) {
                    if (yx.is_valid == 1) {
                        JSONObject yxObj = new JSONObject();
                        yxObj.put("device_no", yx.device_no);
                        yxObj.put("yx_no", yx.yx_no);
                        yxObj.put("value", yx.value);
                        yxArray.add(yxObj);
                    }
                }
                if (yxArray.size() > 0) {
                    JSONObject data = new JSONObject();
                    data.put("data", yxArray);
                    sendPostRequest("/api/realtime/yxbatch", data);
                }
            }
            
            // 批量推送遥测数据
            List<myeletric.device.MyYC> allYC = myeletric.device.MyYCContainer.getSinTon().getAllYC();
            if (allYC != null && allYC.size() > 0) {
                JSONArray ycArray = new JSONArray();
                for (myeletric.device.MyYC yc : allYC) {
                    if (yc.is_valid) {
                        JSONObject ycObj = new JSONObject();
                        ycObj.put("device_no", yc.device_no);
                        ycObj.put("yc_no", yc.yc_no);
                        ycObj.put("value", yc.yc_value);
                        ycArray.add(ycObj);
                    }
                }
                if (ycArray.size() > 0) {
                    JSONObject data = new JSONObject();
                    data.put("data", ycArray);
                    sendPostRequest("/api/realtime/ycbatch", data);
                }
            }
            
            // 批量推送转发遥信数据
            List<myeletric.device.MyTransYX> allTransYX = myeletric.device.MyTransYXContainer.getSinTon().getAllTransYX();
            if (allTransYX != null && allTransYX.size() > 0) {
                JSONArray transyxArray = new JSONArray();
                for (myeletric.device.MyTransYX transyx : allTransYX) {
                    if (transyx.value_valid) {
                        JSONObject transyxObj = new JSONObject();
                        transyxObj.put("gateway_no", transyx.gateway_no);
                        transyxObj.put("trans_no", transyx.trans_no);
                        int sendValue = transyx.yx_value;
                        if (transyx.is_reserve) {
                            sendValue = transyx.yx_value == 0 ? 1 : 0;
                        }
                        transyxObj.put("yx_value", sendValue);
                        transyxObj.put("need_upload", transyx.need_upload);
                        transyxObj.put("value_valid", transyx.value_valid);
                        transyxArray.add(transyxObj);
                    }
                }
                if (transyxArray.size() > 0) {
                    JSONObject data = new JSONObject();
                    data.put("data", transyxArray);
                    sendPostRequest("/api/realtime/transyxbatch", data);
                }
            }
            
            // 批量推送转发遥测数据
            List<myeletric.device.MyTransYC> allTransYC = myeletric.device.MyTransYCContainer.getSinTon().getAllTransYC();
            if (allTransYC != null && allTransYC.size() > 0) {
                JSONArray transycArray = new JSONArray();
                for (myeletric.device.MyTransYC transyc : allTransYC) {
                    if (transyc.value_valid) {
                        JSONObject transycObj = new JSONObject();
                        transycObj.put("gateway_no", transyc.gateway_no);
                        transycObj.put("trans_no", transyc.trans_no);
                        transycObj.put("yc_value", transyc.yc_value);
                        transycObj.put("need_upload", transyc.need_upload);
                        transycObj.put("value_valid", transyc.value_valid);
                        transycArray.add(transycObj);
                    }
                }
                if (transycArray.size() > 0) {
                    JSONObject data = new JSONObject();
                    data.put("data", transycArray);
                    sendPostRequest("/api/realtime/transycbatch", data);
                }
            }
        } catch (Exception e) {
            // 静默处理
        }
    }
    
    /**
     * 发送POST请求
     */
    private void sendPostRequest(String path, JSONObject data) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(webServerUrl + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            
            // 发送数据
            String jsonStr = data.toJSONString();
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonStr.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }
            
            // 获取响应
            int responseCode = conn.getResponseCode();
            // 只在调试模式下记录失败
            // if (responseCode != 200) {
            //     MyLog.getSinTon().log("Push data failed, response code: " + responseCode);
            // }
            
        } catch (Exception e) {
            // 静默处理连接错误，避免日志刷屏
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
