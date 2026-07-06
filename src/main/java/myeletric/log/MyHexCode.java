package myeletric.log;


import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;

import java.time.LocalTime;
import java.util.Base64;

//十六进制报文
public class MyHexCode {


    public int channel_no = 0;
    public int gather_no = 0;
    public byte[] code = null;
    public int send_tick = 0;
    public int send_flag = 0;

    public String toJson(){

        String sJson = "";
        try{
            JSONObject obj = new JSONObject();
            obj.put("channel_no", channel_no);
            obj.put("gather_no", gather_no);
            obj.put("code", Base64.getEncoder().encode(code));
            obj.put("send_tick", send_tick);
            obj.put("send_flag", send_flag);
            sJson = obj.toJSONString();
        }
        catch (Exception ex){

        }
        return sJson;
    }

    public MyHexCode(int nChannelNO,int  sendFlag,byte[] cmd){
        channel_no = nChannelNO;
        send_flag = sendFlag;
        send_tick = CommonFun.GetTick();
        code = cmd;

    }
}
