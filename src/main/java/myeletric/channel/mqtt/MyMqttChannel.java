package myeletric.channel.mqtt;

import com.alibaba.fastjson.JSONObject;
import myeletric.channel.MyChannel;
import myeletric.common.utils.CommonFun;
import myeletric.device.*;
import myeletric.gather.MyGather;
import myeletric.gather.mqtt.MyMqttSlaveGather;
import myeletric.gather.mqtt.MyMqttTransGather;
import myeletric.log.MyLog;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;

public class MyMqttChannel extends MyChannel {


    //通道名称
    private String channelName = "";
    private String SERVER_URL = "tcp://134.175.52.44:6200";
    private String clientid  = "clientmy2000";
    private MqttClient client;
    private MqttConnectOptions options;
    private String userName = "mbclient";
    private String passWord = "my3332361";
    private List<String> lstTopic = new ArrayList<String>();
    private boolean is_working = true;
    private boolean is_need_ReSubcribe = false;          //是否需要重新订阅，用于重新连接后订阅消息
    private boolean has_subcribe_connected = false;

    private boolean is_connected = false;
    //已经启动的标志位
    private boolean has_started  = false;
    private final Object publishLock = new Object();
    //数据发送队列缓冲
    private LinkedBlockingQueue<MqttMsg> queue_send = new LinkedBlockingQueue<MqttMsg>();

    //数据接收队列缓冲
    private  LinkedBlockingQueue<MqttMsg> queue_rec = new LinkedBlockingQueue<MqttMsg>();


    //默认构造函数
    public MyMqttChannel(){

    }


    //判断是否已经启动
    public boolean hasStarted()
    {
        return  has_started;
    }


    //断开连接事件
    public void OnDisconnected()
    {
        String sData = "";
    }

    //重新连接事件回调
    public void OnReconnected()
    {
        is_need_ReSubcribe = true;
    }

    //发送数据
    @Override
    public void sendData(int nGatherNO,Object data){

        MqttMsg msg = (MqttMsg)data;
        if (null != data)
        {
            try
            {
                queue_send.put(msg);

            }
            catch (Exception ex)
            {
                String sMessage = ex.getMessage();
            }
        }

    }


    @Override
    public void OnReceived(Object data) {

        MqttMsg msg = (MqttMsg)data;
        if (null != msg)
        {
            try
            {
                queue_rec.put(msg);
            }
            catch (Exception ex)
            {

            }

        }
    }


    public void OnConnected() {
        is_connected = true;
        SubcribeGather();


    }

    //订阅Gather的数据
    private void SubcribeGather()
    {
        //添加设备的订阅
        try
        {
            //采集从机的响应数据
            String sTopic = "";
            for (MyGather gather : gather_lst){
                if (null != gather && gather.getDevice() != null){
                    MyDevice gatherDevice = gather.getDevice();
                    if (gather instanceof MyMqttSlaveGather){         //采集网关
                        sTopic = "response/" + gatherDevice.com_param;
                        client.subscribe(sTopic,1,null);
                    }
                    else if (gather instanceof MyMqttTransGather){    //转发网关
                        sTopic = "request/" + gatherDevice.com_param;
                        client.subscribe(sTopic,1,null);
                    }

                }
            }

        }
        catch (Exception ex)
        {
            MyLog.getSinTon().log("mqtt异常："+ex.getMessage());
        }

    }

    //取消Gather的订阅
    private void UnsubcribeGather( )
    {

        //添加设备的订阅
        try
        {
            //采集从机的响应数据
            String sTopic = "";
            for (MyGather gather : gather_lst){
                if (null != gather && gather.getDevice() != null){
                    MyDevice gatherDevice = gather.getDevice();
                    if (gatherDevice.device_type == 1){         //采集网关
                        sTopic = "response/" + gatherDevice.com_param;
                        client.unsubscribe(sTopic);
                    }
                    else if (gatherDevice.device_type == 2){    //转发网关
                        sTopic = "request/" + gatherDevice.com_param;
                        client.unsubscribe(sTopic);
                    }

                }
            }

        }
        catch (Exception ex)
        {
            MyLog.getSinTon().log("mqtt异常："+ex.getMessage());
        }

    }


    //启动mqtt数据采集通道
    @Override
    public void start()
    {


        try
        {
            super.start();

            has_started = true;
            if (channelName != null && channelName.equals(""))
            {
                clientid = channelName;
            }


            clientid = "client"+ DateTime.now().toString();
            client = new MqttClient(SERVER_URL, clientid, new MemoryPersistence());
            options = new MqttConnectOptions();
            String[] ServerArray = new String[1];
            ServerArray[0] = SERVER_URL;
            options.setServerURIs(ServerArray);
            options.setCleanSession(true);
            options.setUserName(userName);
            options.setPassword(passWord.toCharArray());
            options.setMaxInflight(1000);
            options.setConnectionTimeout(30);
            options.setKeepAliveInterval(120);    //120秒一次的心跳保持
            options.setAutomaticReconnect(true);   //设置自动重连
            options.setCleanSession(true);

            //连接服务器
            client.setCallback(new MyChannelMqttCallback(this));
            client.connect(options);

            //启动发送和接收线程
            System.out.print("Start MQTT OK!");



        }
        catch (Exception ex)
        {
            String err = ex.getMessage();
            err  ="";
            System.out.print("启动Mqtt失败!"+err);
        }


    }

    //发送线程函数
    @Override
    public void sendFunc() {

        while (is_working)
        {
            try{
                Thread.sleep(10);

                if (queue_send.size() != 0)
                {
                 /*   MqttMsg msg = queue_send.poll();
                    if (msg != null)
                    {

                        Thread.sleep(10);
                        if(!is_connected){
                            Thread.sleep(5000);
                            continue;
                        }
                        client.publish(msg.topic, msg.preload, 1, false);
                        MyLog.getSinTon().log("send mqtt data:"+msg.topic);
                        Thread.sleep(50);
                    }*/
                }
            }
            catch (Exception ex){

            }

        }

    }

    //通过SN获取Gather
    public MyGather getGatherBySN(String sn){

        for(int i = 0; i < gather_lst.size(); i++){

            MyGather gather = gather_lst.get(i);
            if (null != gather && gather.getDevice() != null && gather.getDevice().com_param.equals(sn)){
                return gather;
            }
        }
        return null;
    }

    //通过SN获取Gather
    public MyDevice getDeviceByDeviceKey(String sn){
        return null;
    }

    //数据接收线程
    @Override
    public void readFunc() {

        int nSleepCounter = 0;

        while (is_working)
        {
            try{
                Thread.sleep(20);
            }
            catch (Exception ex)
            {

            }

            //判断是否重连的，需要重新订阅
            if (is_need_ReSubcribe)
            {
                is_need_ReSubcribe = false;

                UnsubcribeGather();
                SubcribeGather();
            }

            //判断是哪个设备的消息，直接调用它Gather
            while (queue_rec.size() != 0)
            {
                MqttMsg msg = queue_rec.poll();
                boolean bEnd = false;

                if (null != msg && msg.topic != null && !msg.equals(""))
                {
                    //处理子站响应信息
                    if (msg.topic.contains("response"))
                    {
                        int nIndex = msg.topic.indexOf("response");
                        String sn = msg.topic.substring(nIndex+9,msg.topic.length());
                        MyGather gather = getGatherBySN(sn);
                        if (null != gather)
                        {
                            gather.onReceived(msg);
                        }
                    }
                    else if(msg.topic.contains("request"))
                    {
                        int nIndex = msg.topic.indexOf("request");
                        String sn = msg.topic.substring(nIndex+8,msg.topic.length());
                        MyGather gather = getGatherBySN(sn);
                        if (null != gather)
                        {
                            gather.onReceived(msg);
                        }
                    }
                }
            }

            //发送数据
            try
            {
                if (queue_send.size() <= 0)
                {
                    continue;
                }

                MqttMsg msg = queue_send.poll();
                if (msg != null)
                {

                    Thread.sleep(10);
                    if(!is_connected){
                        Thread.sleep(5000);
                        continue;

                    }

                    client.publish(msg.topic, msg.preload, 1, false);
                    MyLog.getSinTon().log("send mqtt data:"+msg.topic);
                    Thread.sleep(50);
                }

            }
            catch (Exception ex)
            {
                int  kkk =0;
            }
        }
    }


    //发送数据
    public void sendMsg(MqttMsg msg){

        try{
            if (is_connected){
                client.publish(msg.topic,msg.preload,1,false);
            }

        }
        catch (Exception ex){

        }
    }

}
