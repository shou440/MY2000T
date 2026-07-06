package myeletric.device.yx;


import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyTransYCContainer;
import myeletric.device.MyTransYXContainer;
import myeletric.log.MyLog;

import java.time.LocalDateTime;

//实时遥信对象
public class MyYX {

    //遥信索引
    public int yx_index = 0;
    //设备名称
    public int device_no= 0;

    //信号索引
    public int yx_no = 0;

    //信号描述
    public String yx_name = "";

    //0值描述
    public String value0_dec="";

    //1值描述
    public String value1_dec="";



    //值映射表
    public String value_map = "";

    public int is_valid = 0;

    public boolean is_reserve = false;

    public boolean soe_flag = false;

    //值
    public int  value = 0;

    //数据刷新的时间戳
    public int fresh_tick = 0;

    public String fresh_time_str = "";

    //设置更新时间
    public LocalDateTime tm_fresh;

    public void setValue(int nYXValue){
        value = nYXValue;
        is_valid = 0;
        fresh_tick = CommonFun.GetTick();

        MyTransYXContainer.getSinTon().freshValue(device_no,yx_no,nYXValue);

    }

    public boolean load(JSONObject json)
    {
        if (null == json){
            return false;
        }

        try{
            yx_index = json.getInteger("yx_index");
            device_no = json.getInteger("device_no");
            yx_no = json.getInteger("yx_no");
            yx_name = json.getString("yx_name");
            value0_dec = json.getString("value0_dec");
            value1_dec = json.getString("value1_dec");
            value_map = json.getString("value_map");
            int nReserve = json.getInteger("is_reserve");
            if (nReserve == 1){
                is_reserve = true;
            }
            else{
                is_reserve = false;
            }

            int nSOE = json.getInteger("soe_flag");
            if (nSOE == 1){
                soe_flag = true;
            }
            else{
                soe_flag = false;
            }

            return true;
        }
        catch (Exception ex){

            MyLog.getSinTon().log("读取设备遥信配置数据异常："+ex.getMessage());
            return false;
        }
    }

}
