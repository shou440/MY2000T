package myeletric.device;


import com.alibaba.fastjson.JSONObject;
import myeletric.log.MyLog;

//转发遥信
public class MyTransYX {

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
    public int yx_no = 0;
    public boolean is_reserve = false;

    public Integer yx_value = 0;
    public Boolean need_upload = false;
    public Boolean value_valid = false;

    public void setValue(Integer nValue){

        if (nValue != yx_value){
            need_upload = true;
        }
        yx_value = nValue;
        value_valid = true;
    }

    public boolean load(JSONObject jsonTransYX)
    {
        if (null == jsonTransYX)
        {
            return false;
        }

        try
        {
            gateway_no = jsonTransYX.getInteger("gateway_no");
            trans_no = jsonTransYX.getInteger("trans_no");
            device_no = jsonTransYX.getInteger("device_no");
            yx_no = jsonTransYX.getInteger("yx_no");

            int nReserve = jsonTransYX.getInteger("is_reserve");
            if (nReserve == 0)
            {
                is_reserve = false;
            }
            else
            {
                is_reserve = true;
            }
            
            Object yxValueObj = jsonTransYX.get("yx_value");
            if (yxValueObj != null) {
                if (yxValueObj instanceof String) {
                    String yxValueStr = (String) yxValueObj;
                    if (!yxValueStr.isEmpty()) {
                        yx_value = Integer.parseInt(yxValueStr);
                    } else {
                        yx_value = 0;
                    }
                } else {
                    yx_value = jsonTransYX.getInteger("yx_value");
                    if (yx_value == null) {
                        yx_value = 0;
                    }
                }
            }
            
            Object needUploadObj = jsonTransYX.get("need_upload");
            if (needUploadObj != null) {
                if (needUploadObj instanceof String) {
                    String needUploadStr = (String) needUploadObj;
                    need_upload = !needUploadStr.isEmpty() && !"false".equalsIgnoreCase(needUploadStr) && !"0".equals(needUploadStr);
                } else {
                    need_upload = jsonTransYX.getBoolean("need_upload");
                    if (need_upload == null) {
                        need_upload = false;
                    }
                }
            }
            
            Object valueValidObj = jsonTransYX.get("value_valid");
            if (valueValidObj != null) {
                if (valueValidObj instanceof String) {
                    String valueValidStr = (String) valueValidObj;
                    value_valid = !valueValidStr.isEmpty() && !"false".equalsIgnoreCase(valueValidStr) && !"0".equals(valueValidStr);
                } else {
                    value_valid = jsonTransYX.getBoolean("value_valid");
                    if (value_valid == null) {
                        value_valid = false;
                    }
                }
            }
        }
        catch (Exception e)
        {
            MyLog.getSinTon().log("加载遥信转发数据异常："+e.getMessage());
            return false;
        }


        return true;
    }
}
