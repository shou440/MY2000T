package myeletric.channel;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.channel.mqtt.MqttMsg;
import myeletric.channel.mqtt.MyMqttChannel;
import myeletric.channel.serial.MySerialChannel;
import myeletric.channel.serial.MySerialTransChannel;
import myeletric.channel.tcpclient.MyTcpClientChannel;
import myeletric.channel.tcpclient.tcpclientsync.MyTcpClientSyncChannel;
import myeletric.channel.tcpserver.MyTcpServerChannel;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyDeviceContainer;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;

//通道容器单件对象
public class MyChannelContainer {

    public static MyChannelContainer sinTon = null;
    private HashMap<Integer, MyChannel> map_channel = new HashMap<Integer, MyChannel>();
    ArrayList lst_channel = new ArrayList();
    public boolean has_loaded = false;
    private MyMqttChannel mqtt_channel = null;


    public static MyChannelContainer getSinTon() {
        if (sinTon == null) {
            sinTon = new MyChannelContainer();
        }
        return sinTon;
    }

    public MyChannel getItem(int nChannelNO) {
        return map_channel.get(nChannelNO);
    }

    public ArrayList getAll(){
       /* ArrayList lst = new ArrayList();
        for (MyChannel myChannel : map_channel.values()) {
            lst.add(myChannel);
        }*/
        return lst_channel;
    }



    /*
     @ 函数名称:   createChannel
     @ 说明:      根据通道类型创建通道对象
     @ 参数:      1、sChannelType，通道类型
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public void sendMqttJson(String sJson) {

        if (mqtt_channel != null){
            MqttMsg msg = new MqttMsg();
            msg.topic = "debug/"+mqtt_channel.com_param;
            msg.preload = sJson.getBytes(StandardCharsets.UTF_8);
            mqtt_channel.sendData(0,msg);
        }
    }

    /*
      @ 函数名称:   createChannel
      @ 说明:      根据通道类型创建通道对象
      @ 参数:      1、sChannelType，通道类型
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyChannel createChannel(JSONObject jsonObject) {

        if (null == jsonObject) {
            return null;
        }

        MyChannel channel = null;
        try {
            String sChannelType = jsonObject.getString("channel_type");
            if (null == sChannelType) {
                return null;
            }

            //创建通道
            if (sChannelType.toLowerCase().equals("tcpclientsync")) {
                channel = new MyTcpClientSyncChannel();
            }
            else if (sChannelType.toLowerCase().equals("tcpclient")) {
                channel = new MyTcpClientChannel();
            }
            else if (sChannelType.toLowerCase().equals("tcpserver")) {
                channel = new MyTcpServerChannel();
            }
            else if (sChannelType.toLowerCase().equals("mqtt")){
                channel = new MyMqttChannel();
                mqtt_channel = new MyMqttChannel();
            }
            else if (sChannelType.toLowerCase().equals("serial")){
                channel = new MySerialChannel();
            }
            else if (sChannelType.toLowerCase().equals("serialtrans")){
                channel = new MySerialTransChannel();
            }



            //装载通道数据
            if (null != channel){
                if (channel.loadDB(jsonObject)){
                    return channel;
                }
                return null;
            }
        } catch (Exception ex) {
            MyLog.getSinTon().log("读取通道数据错误：" + ex.getMessage());
        }

        return null;

    }

    /*
       @ 函数名称:   addItem
       @ 说明:      添加通道
       @ 参数:      1、nChannelNO，通道号
                   2、myChannel，通道对象
       @ 返回值:    true,成功,false:失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public boolean addItem(MyChannel myChannel) {

        if (null == myChannel) {
            return false;
        }
        try {
            if (map_channel.containsKey(myChannel.channel_no)) {
                return false;
            }
            map_channel.put(myChannel.channel_no, myChannel);
            lst_channel.add(myChannel);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /*
       @ 函数名称:   loadDB
       @ 说明:      从设备的JSON文件中装载t通道数据
       @ 参数:      1、sFile，文件名称，含路径
       @ 返回值:    true:装载成功,false:装载失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public boolean loadDB(String sFile) {

        try {

            String sContent = CommonFun.readFileByLines(sFile);
            JSONArray jsonArr = JSONArray.parseArray(sContent);
            for (int i = 0; i < jsonArr.size(); i++) {

                JSONObject jsonObject = jsonArr.getJSONObject(i);
                MyChannel channel = createChannel(jsonObject);
                if (null != channel) {
                    addItem(channel);
                }
            }

        } catch (Exception ex) {
            MyLog.getSinTon().log("装载通道数据错误:" + ex.getMessage());
            return false;
        }

        boolean has_loaded = true;
        return true;
    }

    /*
      @ 函数名称:   start
      @ 说明:      启动所有的通道的通讯
      @ 参数:      无
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public void start() {

        for (MyChannel myChannel : map_channel.values()) {

            try{
                myChannel.bindDeviceAndGather();
                myChannel.start();

            }
            catch (Exception ex){

            }

        }
    }

    public  int getNumberOfChannels() {
        return map_channel.size();
    }
}