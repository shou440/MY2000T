package myeletric.device;

import com.alibaba.fastjson.JSONObject;
import myeletric.log.MyLog;

public class MyTransYC {
    /**********************************************************************************
     *                    属性定义
     *  1、gateway_no,网关号
     *  2、trans_no,转发点号
     *  3、device_no,设备号
     *  4、yx_no，遥信号
     *  5、is_reserve，是否取反
     *
     ***********************************************************************************/
    public int gateway_no = 0;
    public int trans_no = 0;
    public int device_no = 0;
    public int yc_no = 0;
    public double scale = 1.0;

    public float yc_value = 0.0f;
    public boolean need_upload = false;
    public boolean value_valid = false;
    public long fresh_tick = 0;
    public boolean isNeed_upload = false;

    //人工置数
    public void mannerSetValue(float fValue){
        float fDelt = 0.0f;
        if (fValue >= yc_value){
            fDelt = fValue - yc_value;
        }
        else{
            fDelt = fValue;
        }

        MyYC yc = MyYCContainer.getSinTon().getItem(device_no,yc_no);
        if (null == yc){
            return;
        }

        if(fDelt > yc.threshod){
            need_upload = true;
        }
        yc_value = fValue;
        value_valid = true;
    }

    //设置值
    public void setValue(float fValue,long lTick,boolean needUpload){



        yc_value   = fValue*(float)scale;
        fresh_tick = lTick;
        value_valid = true;
        need_upload = needUpload;
    }

    public float getYCValue(){

        return yc_value;
    }

    public boolean load(JSONObject jsonTransYC)
    {
        if (null == jsonTransYC)
        {
            return false;
        }

        try
        {
            gateway_no = jsonTransYC.getInteger("gateway_no");
            trans_no = jsonTransYC.getInteger("trans_no");
            device_no = jsonTransYC.getInteger("device_no");
            yc_no = jsonTransYC.getInteger("yc_no");
            scale = jsonTransYC.getDouble("scale");
            isNeed_upload = false;

        }
        catch (Exception e)
        {
            return false;
        }

        return true;
    }
}
