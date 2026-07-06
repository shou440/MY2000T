package myeletric.debug;

import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.config.MyConfig;
import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class CodePakageContainer {

    public static CodePakageContainer sinTon = null;
    private Integer gather_no = 0;
    private boolean debug_flag = false;
    private boolean qmtt_flag = true;            //是否启用mqtt发布数据
    private DateTime tm_last_mqtt = new DateTime();
    public static String device_sn = "MY2000G_JSKZGF";

    private LinkedBlockingQueue<CodePakage> queue_code = new LinkedBlockingQueue<CodePakage>();

    public static  CodePakageContainer getSinton()
    {
        if (null == sinTon)
        {
            sinTon = new CodePakageContainer();

           // CodePakageContainer.device_sn= MyConfig.getSingleton().ge();
           // MyMqttStub.getTheMyMqttStub().Subcribe(CodePakageContainer.device_sn);
        }

        return sinTon;
    }

    public void setDebugGateway(Integer gatherNO)
    {
        gather_no = gatherNO;
        debug_flag = true;
    }

    public void resetDebug()
    {
        gather_no = 0;
        debug_flag = false;
    }

    public void setMqttDebugFlag(boolean flag){
        qmtt_flag = flag;
        tm_last_mqtt = new DateTime();
    }

    public boolean IsNeedDebug()
    {
        return debug_flag;
    }

    /*
        @ 说明:   添加调试报文
        @ 参数:   1、pag,16进制的报文字符串、时间信息、网关名称
        @ 返回值: 无
        @ 作者:   zxr
        @ 日期:   2023-10-12
     */
    public void addCode(CodePakage pag)
    {

        if (pag != null && pag.device_no == gather_no)
        {
            try
            {
                if (queue_code.size() > 10000)
                {
                    queue_code.clear();
                }

                queue_code.put(pag);
            }
            catch (Exception ex)
            {
            }

        }
    }


    /*
        @ 说明:   添加调试报文
        @ 参数:   1、code,报文字节数据
                 2、sGateWayName，网关名称
                 3、sDeviceName，设备名称
        @ 返回值: 无
        @ 作者:   zxr
        @ 日期:   2023-10-12
     */
    public void addCode(byte[] code, Integer gatherNO, String sDeviceName,boolean sendOrRec)
    {

        String sHexCode = CommonFun.byteArrayToHexStr(code);    //转换16进制字符串
        sHexCode = CommonFun.insertSpacesWithRegex(sHexCode);   //加入空格
        sHexCode = CommonFun.insertNewlinesWithRegex(sHexCode); //每50个字符换行
        DateTime tm = DateTime.now();
        String strTime = String.format("%02d:%02d:%02d",tm.getHourOfDay(),tm.getMinuteOfHour(),tm.getSecondOfMinute());
        int sendFlag = 0;
        if (sendOrRec){
            sendFlag = 1;
        }

        CodePakage codePage = new CodePakage(gatherNO,strTime,sDeviceName,sHexCode,sendFlag);
        addCode(codePage);

      /*  //主动通知客户端
        if (IsNeedDebug()){
            if (codePage != null && codePage.getGather_no() == this.gather_no){
                MyWebSocketServer.getSinTon().sendDebugCode(codePage);

            }

        }
        //主动通过mqtt发送
        if (qmtt_flag){

            int nGap = CommonFun.GetGap(DateTime.now(),tm_last_mqtt);
            if (nGap > 3700){
                qmtt_flag = false;
            }

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("gather_no", gather_no);
            if (sendOrRec){
                jsonObject.put("send_flag", 1);
            }
            else{
                jsonObject.put("send_flag", 0);
            }
            jsonObject.put("device_name", sDeviceName);
            jsonObject.put("time_str",strTime);
            jsonObject.put("code", codePage.getHexcode());
            String sRet = jsonObject.toJSONString();

            String sDevNO = String.format("%d",gatherNO);
            MyMqttStub.getTheMyMqttStub().publish("/debug_code/"+device_sn+"/"+sDevNO+"/",sRet);


        }*/
    }

    public List<CodePakage> fetchLst()
    {
        List<CodePakage> arrLst = new ArrayList<>();
        try
        {
            while(queue_code.size()>0)
            {
                arrLst.add(queue_code.poll());
            }
        }
        catch (Exception ex)
        {

        }
        return arrLst;
    }

}
