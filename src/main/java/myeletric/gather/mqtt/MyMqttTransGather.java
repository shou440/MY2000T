package myeletric.gather.mqtt;
import com.alibaba.fastjson.JSONObject;
import myeletric.channel.mqtt.MqttMsg;
import myeletric.common.utils.CommonFun;
import myeletric.device.*;
import myeletric.device.yx.MyYX;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import java.util.Base64;
import java.util.List;

//mqtt转发采集器
public class MyMqttTransGather extends MyGather {

    public final static int MQTTGATHER_STATE_IDEL                = 0x00;       //采集器状态:空闲状态
    public final static int MQTTGATHER_STATE_INSERT              = 0x03;       //采集器状态:插入命令状态


    public MyMqttTransGather(MyDevice device) {
        super(device);
    }

    //处理读取子站数据
    private void proccessTransYC(JSONObject jsonQuest){

        if (device == null ){
            return;
        }

        //获取该设备的遥测转发数据
        List<MyTransYC> lst = MyTransYCContainer.getSinTon().getDeviceTransYCLst(device.device_no);
        if (null == lst || lst.size() == 0){
            return;
        }

        int nYCCount = lst.size();
        byte[] cmd = new byte[nYCCount*6];
        int index = 0;
        for(MyTransYC transYC : lst){

            if (transYC != null){

                cmd[index++] = (byte)((transYC.trans_no>>8)&0xFF);
                cmd[index++] = (byte)((transYC.trans_no)&0xFF);

                MyYC yc = MyYCContainer.getSinTon().getItem(transYC.device_no,transYC.yc_no);
                if (null != yc){

                    byte[] bytValue = CommonFun.float2Bytes((float)yc.getValue());
                    cmd[index++] = bytValue[0];
                    cmd[index++] = bytValue[1];
                    cmd[index++] = bytValue[2];
                    cmd[index++] = bytValue[3];
                }
                else{
                    cmd[index++] = 0x00;
                    cmd[index++] = 0x00;
                    cmd[index++] = 0x00;
                    cmd[index++] = 0x00;
                }
            }
            else{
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
        jsonRet.put("cmd","gettransyc");
        jsonRet.put("result","success");
        jsonRet.put("data",base64String);


        String sRet = jsonRet.toJSONString();

        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+device.com_param;
        msg.preload = sRet.getBytes();

        sendData(msg);
    }

    //采集遥信数据
    private void proccessParam(JSONObject jsonCmd){

        if (null == jsonCmd){
            return;
        }

        int nParamNO = 0;
        float fValue = 0.0f;

        try{
            nParamNO = jsonCmd.getInteger("param_no");
            fValue = jsonCmd.getFloat("param_value");

            onSetParam(nParamNO,fValue);
        }
        catch (Exception ex){

        }

    }
    //转发遥信子站数据
    private void proccessTransYX(JSONObject jsonQuest){

        if (device == null ){
            return;
        }

        //获取该设备的遥测转发数据
        List<MyTransYX> lst = MyTransYXContainer.getSinTon().getDeviceTransYXLst(device.device_no);
        if (null == lst || lst.size() == 0){
            return;
        }

        int nYCCount = lst.size();
        byte[] cmd = new byte[nYCCount*3];
        int index = 0;
        for(MyTransYX transYX : lst){

            if (transYX != null){

                cmd[index++] = (byte)((transYX.trans_no>>8)&0xFF);
                cmd[index++] = (byte)((transYX.trans_no)&0xFF);
                cmd[index++] = (byte)((transYX.yx_value)&0xFF);
            }
            else{
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;
                cmd[index++] = 0x00;

            }
        }
        String base64String = Base64.getEncoder().encodeToString(cmd);
        JSONObject jsonRet = new JSONObject();
        jsonRet.put("cmd","gettransyx");
        jsonRet.put("result","success");
        jsonRet.put("data",base64String);


        String sRet = jsonRet.toJSONString();

        MqttMsg msg = new MqttMsg();
        msg.topic = "response/"+device.com_param;
        msg.preload = sRet.getBytes();

        sendData(msg);
    }

    //处理整个子站的遥测
    private void proccessYC(JSONObject jsonQuest){

        if (device == null ){
            return;
        }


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
        msg.topic = "response/"+device.com_param;
        msg.preload = sRet.getBytes();

        sendData(msg);
    }

    //获取遥信值
    private void proccessYX(JSONObject jsonQuest){

        if (device == null ){
            return;
        }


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
        msg.topic = "response/"+device.com_param;
        msg.preload = sRet.getBytes();

        sendData(msg);
    }


    //转发遥信子站数据
    private void proccessSetYX(JSONObject jsonCmd){

        if (null == jsonCmd){
            return;
        }

        int nDevNO = 0;
        int nYXNO = 0;
        int nYXValue = 0;
        try{
            nDevNO = jsonCmd.getInteger("device_no");
            nYXNO = jsonCmd.getInteger("yx_no");
            nYXValue = jsonCmd.getInteger("yx_value");
            MyYX yx = MyYXContainer.getSinTon().getItem(nDevNO,nYXNO);
            if (null != yx){
                yx.setValue(nYXValue);
            }
        }
        catch (Exception ex){

        }

    }


    //采集器发送数据
    @Override
    public void sendData(Object obj){

        MqttMsg msg = (MqttMsg) obj;
        if (null == msg){
            return;
        }

        channel.sendData(device.device_no,msg);
    }

    //接收数据回调函数
    @Override
    public void onReceived(Object obj){

        try{
            MqttMsg msg = (MqttMsg) obj;
            if (null == msg || device == null){
                return;
            }

            //提取标题:检查是否为下位机的报文，是否为该下位机的标识
            String sTopic = msg.topic;
            if (null == sTopic
                    || !sTopic.toLowerCase().contains("request")
                    || !sTopic.toLowerCase().contains(device.com_param))

            {
                return;
            }

            //提取内容
            try{
                String sJson = new String(msg.preload);
                JSONObject jsonObject = JSONObject.parseObject(sJson);
                String sCmd = jsonObject.getString("cmd");

                if (sCmd.toLowerCase().equals("gettransyc")){        //获取该转发设备的遥测
                    proccessTransYC(jsonObject);
                }
                else if (sCmd.toLowerCase().equals("gettransyx")){   //获取该转发设备的遥信
                    proccessTransYX(jsonObject);
                }
                else if (sCmd.toLowerCase().equals("getyc")){         //获取系统的所有遥测
                    proccessYC(jsonObject);
                }
                else if (sCmd.toLowerCase().equals("getyx")){         //获取系统的所有遥信
                    proccessYX(jsonObject);
                }
                else if (sCmd.toLowerCase().equals("setyx")){
                    proccessSetYX(jsonObject);
                }
                else if (sCmd.toLowerCase().equals("setparam")){   //设置定值
                    proccessParam(jsonObject);
                }
            }
            catch (Exception ex){
                MyLog.getSinTon().log("mqtt采集器异常:"+ex.getMessage());
            }
        }
        catch (Exception ex){

        }

    }

    //callTick,回调函数
    @Override
    public void callTick() {

    }
}
