package myeletric.gather.mqtt;

import com.alibaba.fastjson.JSONObject;
import myeletric.channel.mqtt.MqttMsg;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyYCContainer;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import java.util.Base64;

public class MyMqttSlaveGather  extends MyGather {

    public final static int MQTTGATHER_STATE_IDEL                = 0x00;       //采集器状态:空闲状态
    public final static int MQTTGATHER_STATE_INSERT              = 0x03;       //采集器状态:插入命令状态


    public MyMqttSlaveGather(MyDevice device) {
        super(device);
    }

    //处理读取子站数据
    private void proccessSlaveYC(byte[] data){

        if (null == device || null == data){
            return;
        }

        if(device.device_no == 10){
            int kk = 0;
        }

        //每个遥测站6个字节
        int nYCCount = data.length/6;
        int index = 0;
        for(int i=0;i<nYCCount;i++){

            int nYCNO = data[index++];
            nYCNO <<= 8;
            nYCNO += data[index++];

            byte[] bytValue = new byte[4];
            bytValue[3] = data[index++];
            bytValue[2] = data[index++];
            bytValue[1] = data[index++];
            bytValue[0] = data[index++];

            float  fValue = 0.0f;
            try{
                fValue = CommonFun.bytes2Float(bytValue);

                //设置遥测值
                MyYCContainer.getSinTon().setYCValue(device.device_no,nYCNO,fValue);
            }
            catch (Exception ex){

            }
        }
    }

    //采集遥信数据
    private void proccessSlaveYX(byte[] data){

        if (null == device || null == data){
            return;
        }

        //每个遥测站6个字节
        int nYXCount = data.length/3;
        int index = 0;
        for(int i=0;i<nYXCount;i++){

            int nYXNO = data[index++];
            nYXNO <<= 8;
            nYXNO += data[index++];

            byte yxValue = data[index++];
            MyYXContainer.getSinTon().setYXValue(device.device_no,nYXNO,yxValue);

        }
    }

    //采集遥信数据
    private void proccessSlaveReal(JSONObject jsonReal){

        if (device.com_param.contains("20260506007"))
        {
                int kk =0;
        }
        else {
                int llk = 0;
        }
        if (null == device || null == jsonReal){
            return;
        }

        //每个遥测站6个字节
        float total_p = jsonReal.getFloat("total_p");
        float total_q = jsonReal.getFloat("total_q");
        float cos = jsonReal.getFloat("cos");
        int nParamNO = jsonReal.getInteger("param_no");
        float param_value = jsonReal.getFloat("param_value");
        float total_caption = jsonReal.getFloat("total_caption");

        MyYCContainer.getSinTon().setYCValue(device.device_no,1,total_p);
        MyYCContainer.getSinTon().setYCValue(device.device_no,2,total_q);
        MyYCContainer.getSinTon().setYCValue(device.device_no,3,cos);
        MyYCContainer.getSinTon().setYCValue(device.device_no,4,nParamNO);
        MyYCContainer.getSinTon().setYCValue(device.device_no,5,param_value);
        MyYCContainer.getSinTon().setYCValue(device.device_no,6,total_caption);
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
                    || !sTopic.toLowerCase().contains("response")
                    || !sTopic.toLowerCase().contains(device.com_param))

            {
                return;
            }

            //提取内容
            try{
                MyLog.getSinTon().log("onReceived topic:"+msg.topic+"\n");


                String sJson = new String(msg.preload);
                JSONObject jsonObject = JSONObject.parseObject(sJson);
                String sCmd = jsonObject.getString("cmd");
                String sRet  = jsonObject.getString("result");


                if (sCmd.toLowerCase().equals("gettransyc")){           //获取遥测
                    String sData = jsonObject.getString("data");
                    byte[] binaryData = Base64.getDecoder().decode(sData);
                    proccessSlaveYC(binaryData);
                }
                else if (sCmd.toLowerCase().equals("gettransyx")){      //获取遥信
                    String sData = jsonObject.getString("data");
                    byte[] binaryData = Base64.getDecoder().decode(sData);
                    proccessSlaveYX(binaryData);
                }
                else if (sCmd.toLowerCase().equals("getreal")){          //获取实时数据
                    proccessSlaveReal(jsonObject);
                }

            }
            catch (Exception ex){
                MyLog.getSinTon().log("mqtt采集器异常:"+ex.getMessage());
            }

        }
        catch (Exception ex){

        }
    }

    //发送的请求命令
    public void sendYCCmd(){

       MqttMsg msg = new MqttMsg();
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("cmd","getreal");
        msg.topic = "request/"+device.com_param;
        msg.preload = jsonObject.toJSONString().getBytes();


        sendData(msg);

    }

    /*
    @ 函数名称:   onSetParam
    @ 说明:      定值参数回调函数
    @ 参数:      无
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */
    @Override
    public void onSetParam(int nParamNO,float fValue) {

        try{

            MqttMsg msg = new MqttMsg();
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("cmd","setparam");
            jsonObject.put("param_no",nParamNO);
            jsonObject.put("param_value",fValue);
            msg.topic = "request/"+device.com_param;
            msg.preload = jsonObject.toJSONString().getBytes();

           sendData(msg);

        }
        catch (Exception ex){

            MyLog.getSinTon().log("lua exception:"+ex.getMessage()+"\n");
        }

    }

    //callTick,回调函数
    @Override
    public void callTick() {

        int nGap = CommonFun.GetGap(last_callTick);
        if (nGap > 300){
            last_callTick = CommonFun.GetTick();
        }
        else{
            return;
        }

        sendYCCmd();

    }
}
