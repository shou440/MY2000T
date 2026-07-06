package myeletric.device;

import com.alibaba.fastjson.JSONObject;
import myeletric.log.MyLog;

import java.time.LocalDateTime;

public class MyYK {

    /*******************************************************************************************************************************************************
     *                 数据定义
     *
     *  1 yk_index,遥控全局索引
     *  2、yk_type，遥控类型
     *  3 device_no,设备号
     *  3 yk_no,遥控号
     *  4 yx_no,遥信号
     *  5 yx_value,遥信值
     *  6 need_sel,遥控是否需要选择
     *  7 sel_timeout,选择超时
     *  8 commit_timeout,执行超时

     ***************************************************************************************************************************************/
    public int yk_index = 0;
    public int yk_type = 0;
    public int device_no = 0;
    public int yk_no = 0;
    public int yx_no = 0;
    public int yx_value = 0;
    public boolean need_sel = true;
    public Integer sel_timeout = 10000;
    public Integer commit_timeout = 30000;
    public String yk_name = "";
    public String yk_dec = "";



    public int getDevice_no(){return device_no;}

    public int getYk_no(){return yk_no;}

    public int getYk_index(){return yk_index;}

    public int getYk_type(){return yk_type;}

    public String getYk_name(){return yk_name;}

    public boolean getSel_flag(){return need_sel;}

    public int getSel_timeout(){return sel_timeout;}

    public int getCommit_timeout(){return  commit_timeout;}

    public int getYX_value() {
        return yx_value;
    }

    public MyYK(){

    }

    /*
       @ 函数名称:   loadDB
       @ 说明:      从Json中装载遥控数据
       @ 参数:      1、json，遥控数据
       @ 返回值:    true:装载成功,false:装载失败
       @ 作者:      zxr
       @ 日期:      2026-3-24
     */
    public boolean loadDB(JSONObject json){

        if (null == json){
            return false;
        }

        try{
            yk_index = json.getInteger("yk_index");
            yk_type = json.getInteger("yk_type");
            device_no = json.getInteger("device_no");
            yk_no = json.getInteger("yk_no");
            yx_no = json.getInteger("yx_no");
            yx_value = json.getInteger("yx_value");
            sel_timeout = json.getInteger("sel_timeout");
            commit_timeout = json.getInteger("commit_timeout");
            yk_name = json.getString("yk_name");
            yk_dec = json.getString("yk_dec");

            int nNeedSel = json.getInteger("need_sel");
            if (nNeedSel == 1){
                need_sel = true;
            }
            else{
                need_sel = false;
            }

            return true;
        }
        catch (Exception ex){

            MyLog.getSinTon().log("读取遥控数据异常："+ex.getMessage());
        }

        return true;


    }
}
