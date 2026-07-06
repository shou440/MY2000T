package myeletric.manage.mqtt;

import com.alibaba.fastjson.JSONObject;
import myeletric.channel.mqtt.MqttMsg;
import myeletric.channel.mqtt.MyChannelMqttCallback;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDeviceContainer;
import myeletric.device.MyYC;
import myeletric.device.MyYCContainer;
import myeletric.device.yx.MyYX;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.joda.time.DateTime;

import java.util.Base64;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class MyMqttStub {

    public static MyMqttStub sinTon = null;

    //通道名称
    private String sn = "";
    private String SERVER_URL = "tcp://134.175.52.44:6200";
    private MqttClient client;
    private MqttConnectOptions options;
    private String userName = "mbclient";
    private String passWord = "my3332361";
    private boolean is_working = true;     //是否需要重新订阅，用于重新连接后订阅消息
    private boolean is_connected = false;
    private int upload_gap = 3;
    private int last_upload_tick = CommonFun.GetTick();
    private  MyMqttStubThread thread_work = null;

    //数据发送队列缓冲
    private LinkedBlockingQueue<MqttMsg> queue_send = new LinkedBlockingQueue<MqttMsg>();

    //数据接收队列缓冲
    private  LinkedBlockingQueue<MqttMsg> queue_rec = new LinkedBlockingQueue<MqttMsg>();


    //默认构造函数
    public MyMqttStub(){

    }

    //获取单件对象
    public static MyMqttStub getSinTon(){
        if(sinTon == null){
            sinTon = new MyMqttStub();
        }
        return sinTon;
    }


    //断开连接事件
    public void OnDisconnected()
    {

        String sData = "";
    }

    //重新连接事件回调
    public void OnReconnected()
    {
        Subcribe();
    }



    //处理实时遥测数据
    public void proccessGetYC()
    {

        //获取该设备的遥测转发数据
        List<MyYC> lst = MyYCContainer.getSinTon().getAll();
        if (null == lst || lst.size() == 0){
            return;
        }

        int nYCCount = lst.size();
        byte[] cmd = new byte[nYCCount*12];    //设备号（2）+遥测号（2）+遥测值（4）+时间（4）
        int index = 0;
        for(MyYC yc : lst){

            if (yc != null){

                //设备号
                cmd[index++] = (byte)((yc.device_no>>8)&0xFF);
                cmd[index++] = (byte)((yc.device_no)&0xFF);

                //遥测号
                cmd[index++] = (byte)((yc.yc_no>>8)&0xFF);
                cmd[index++] = (byte)((yc.yc_no)&0xFF);

                byte[] bytValue = CommonFun.float2Bytes((float)yc.getValue());
                cmd[index++] = bytValue[0];
                cmd[index++] = bytValue[1];
                cmd[index++] = bytValue[2];
                cmd[index++] = bytValue[3];

                int nTick = yc.fresh_tick;
                cmd[index++] = (byte)((nTick>>24)&0xFF);
                cmd[index++] = (byte)((nTick>>16)&0xFF);
                cmd[index++] = (byte)((nTick>>8)&0xFF);
                cmd[index++] = (byte)((nTick)&0xFF);
            }
            else{
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;

                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
            }
        }
        String base64String = Base64.getEncoder().encodeToString(cmd);
        JSONObject jsonRet = new JSONObject();
        jsonRet.put("cmd","getyc");
        jsonRet.put("result","success");
        jsonRet.put("data",base64String);


        String sRet = jsonRet.toJSONString();
        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+sn;
        msg.preload = sRet.getBytes();

        sendMsg(msg);
    }


    //获取遥信值
    private void proccessYX(){

        //获取该设备的遥测转发数据
        List<MyYX> lst = MyYXContainer.getSinTon().getAll();
        if (null == lst || lst.size() == 0){
            return;
        }

        int nYCCount = lst.size();
        byte[] cmd = new byte[nYCCount*9];
        int index = 0;
        for(MyYX yx : lst){

            if (yx != null){

                //设备号
                cmd[index++] = (byte)((yx.device_no>>8)&0xFF);
                cmd[index++] = (byte)((yx.device_no)&0xFF);

                //遥信号
                cmd[index++] = (byte)((yx.yx_no>>8)&0xFF);
                cmd[index++] = (byte)((yx.yx_no)&0xFF);

                //遥信值
                cmd[index++] = (byte)yx.value;

                //时间
                int nTick = yx.fresh_tick;
                cmd[index++] = (byte)((nTick>>24)&0xFF);
                cmd[index++] = (byte)((nTick>>16)&0xFF);
                cmd[index++] = (byte)((nTick>>8)&0xFF);
                cmd[index++] = (byte)((nTick)&0xFF);
            }
            else{
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;

            }
        }
        String base64String = Base64.getEncoder().encodeToString(cmd);
        JSONObject jsonRet = new JSONObject();
        jsonRet.put("cmd","getyx");
        jsonRet.put("result","success");
        jsonRet.put("data",base64String);


        String sRet = jsonRet.toJSONString();

        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+sn;
        msg.preload = sRet.getBytes();

        sendMsg(msg);
    }

    //获取配置文件
    private void proccessGetConfig(){



        JSONObject jsonRet = new JSONObject();
        jsonRet.put("cmd","getconfig");
        try{
           byte[] byteChannel = CommonFun.readFile("config/channel.json");
            byte[] byteDevice = CommonFun.readFile("config/device.json");
            byte[] byteYC = CommonFun.readFile("config/yc.json");
            byte[] byteYX = CommonFun.readFile("config/yx.json");
            byte[] byteYK = CommonFun.readFile("config/yk.json");
            byte[] byteTransYX = CommonFun.readFile("config/transyx.json");
            byte[] byteTransYC = CommonFun.readFile("config/transyc.json");

           jsonRet.put("result","success");

           jsonRet.put("channel",Base64.getEncoder().encodeToString(byteChannel));
           jsonRet.put("device",Base64.getEncoder().encodeToString(byteDevice));
           jsonRet.put("yc",Base64.getEncoder().encodeToString(byteYC));
           jsonRet.put("yx",Base64.getEncoder().encodeToString(byteYX));
            jsonRet.put("yk",Base64.getEncoder().encodeToString(byteYK));
           jsonRet.put("transyx",Base64.getEncoder().encodeToString(byteTransYX));
           jsonRet.put("transyc",Base64.getEncoder().encodeToString(byteTransYC));
        }
        catch (Exception ex){

            jsonRet.put("result","failed:"+ex.getMessage());
            jsonRet.put("data","");

        }

        String sRet = jsonRet.toJSONString();
        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+sn;
        msg.preload = sRet.getBytes();

        MyLog.getSinTon().log("response get config! \n");

        sendMsg(msg);
    }

    //获取总的数据
    public void getTotalData()
    {

        MyLog.getSinTon().log("response get real! \n");
        float fTotalP = MyDeviceContainer.getSinTon().total_P;
        float fTotalQ = MyDeviceContainer.getSinTon().total_Q;
        int   nParamNO = MyDeviceContainer.getSinTon().param_no;
        float fParamValue = MyDeviceContainer.getSinTon().param_value;
        float fTotalCaption = MyDeviceContainer.getSinTon().total_caption;;
        float fS = (float) Math.sqrt((double)(fTotalP*fTotalP+fTotalQ*fTotalQ)) ;
        float fCos = 0;

        if (fS > 0.001){
            fCos = fTotalP/fS;
        }


        JSONObject jsonRet = new JSONObject();
        jsonRet.put("cmd","getreal");
        jsonRet.put("result","success");
        jsonRet.put("total_p",fTotalP);
        jsonRet.put("total_q",fTotalQ);
        jsonRet.put("cos",fTotalQ);
        jsonRet.put("total_caption",fTotalCaption);
        jsonRet.put("param_no",nParamNO);
        jsonRet.put("param_value",fParamValue);

        String sRet = jsonRet.toJSONString();
        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+sn;
        msg.preload = sRet.getBytes();

        MyLog.getSinTon().log("response get real1! \n");

        sendMsg(msg);
    }

    //获取遥信值
    private void proccessSetParam(JSONObject jsonCmd){


        int nParamNO = jsonCmd.getInteger("param_no");
        float fValue = jsonCmd.getFloat("param_value");
        MyDeviceContainer.getSinTon().onParamset(nParamNO,fValue);
    }

    //处理接收到信息
    public void OnReceived(Object data) {

        try {
            MqttMsg msg = (MqttMsg)data;
            if (null != msg)
            {
                if (null != msg && msg.topic != null && msg.topic.contains("request"))
                {
                    MyLog.getSinTon().log("onReceived topic:"+msg.topic+"\n");


                    String sJson = new String(msg.preload);
                    JSONObject jsonObject = JSONObject.parseObject(sJson);
                    String sCmd = jsonObject.getString("cmd");


                    if (sCmd.equals("getyc")){                                //获取设备遥测

                        proccessGetYC();
                    }
                    else if (sCmd.equals("getyx")){                           //获取设备遥信
                        proccessYX();
                    }
                    else if (sCmd.equals("getconfig")){                       //获取配置文件数据
                        proccessGetConfig();
                    }
                    else if (sCmd.equals("setparam")){                       //获取配置文件数据
                        proccessSetParam(jsonObject);
                    }
                    else if (sCmd.equals("getreal")){                        //获取实时数据
                        getTotalData();
                    }
                }

            }
        }
        catch (Exception ex){

        }

    }


    public void OnConnected() {

        is_connected = true;
        Subcribe();


    }

    //订阅Gather的数据
    private void Subcribe()
    {
        //添加设备的订阅
        try
        {
            //采集从机的响应数据
            String sTopic = "";
            sTopic = "request/" + sn;
            client.unsubscribe(sTopic);
            client.subscribe(sTopic,1,null);

            MyLog.getSinTon().log("subcribe topic:"+sTopic+"success!\n");

        }
        catch (Exception ex)
        {
            MyLog.getSinTon().log("mqtt异常："+ex.getMessage());
        }

    }




    //启动mqtt数据采集通道
    public void start()
    {


        try
        {

            //读取配置参数
            JSONObject jsonRet = new JSONObject();
            String sJsonConfig = CommonFun.readFileByLines("config.json");
            jsonRet = JSONObject.parseObject(sJsonConfig);
            sn = jsonRet.getString("sn");
            try
            {
                upload_gap = Integer.parseInt(jsonRet.getString("upload_gap"));
            }
            catch (Exception ex){

            }


            String clientid = sn;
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
            client.setCallback(new MyMqttStubCallback(this));
            client.connect(options);

            thread_work = new MyMqttStubThread(this);
            thread_work.start();

            //启动发送和接收线程
            System.out.print("Start MQTT Stub OK!");
        }
        catch (Exception ex)
        {
            String err = ex.getMessage();
            err  ="";
            System.out.print("启动Mqtt stub 失败!"+err);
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

    /*
     @ 函数名称:   workFunc
     @ 说明:      工作线程
     @ 参数:
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-16
     */
    public void workFunc() {

        while(true){


            try{

                if (upload_gap == 0){
                    Thread.sleep(1000);
                    continue;
                }

                Thread.sleep(upload_gap*1000);

                getTotalData();

            }
            catch (Exception ex){

            }
        }

    }
}
