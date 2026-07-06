package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.log.MyLog;

import java.time.LocalDateTime;

public class MyYC implements Comparable<MyYC>{

    /**********************************************************************************
     *                    属性定义
     *  1、yc_index,遥测总索引
     *  2、device_no,设备号
     *  3、yc_no,遥测号
     *  4、yc_name，遥测名称
     *  5、scale，缩放比例
     *  6、yc_value，属性值
     *  7、yc_weight，单位
     *  8、value_type,属性值类型
     *  9、is_valid，属性值是否有效
     * 10、tm_fresh，刷新时间
     * 11、param_no，关联的定值号
     ***********************************************************************************/
    public int       yc_index = 0;
    public int       device_no = 0;
    public int       yc_no = 0;
    public String    yc_name = "";
    public float     scale = 0.0f;
    public double    yc_value = 0.0f;
    public String    yc_weight="";
    public String    value_type = "";
    public  boolean  is_valid = false;
    public double    threshod = 0.0015;
    public double    up_limit = 0;
    public double    low_limit = 0;
    public int       uplimit_yx_no = 0;
    public int       lowlimit_yx_no = 0;
    public int       param_no = 0;



    //设置更新时间
    public int  fresh_tick = 0;

    private LocalDateTime tm_upt;

    public MyYC()
    {

    }

    public boolean load(JSONObject json)
    {
        if (null == json){
            return false;
        }

        try{
            yc_index = json.getInteger("yc_index");
            device_no = json.getInteger("device_no");
            yc_no = json.getInteger("yc_no");
            yc_name = json.getString("yc_name");
            scale = json.getFloatValue("scale");
            yc_value = 0;
            yc_weight = json.getString("yc_weight");
            value_type = json.getString("value_type");
            up_limit = json.getDouble("up_limit");
            low_limit = json.getDouble("low_limit");
            uplimit_yx_no = json.getInteger("uplimit_yx_no");
            lowlimit_yx_no = json.getInteger("lowlimit_yx_no");


            int nValid = json.getInteger("is_valid");
            if (nValid == 1){
                is_valid = true;
            }
            else{
                is_valid = false;
            }
            param_no = json.getInteger("param_no");

            return true;
        }
        catch (Exception ex){

            MyLog.getSinTon().log("读取设备遥测配置数据异常："+ex.getMessage());
            return false;
        }
    }


    public void setValue(double dValue)
    {
        //判断值是否超过死区，超过则触发上送标志
        double dNew = dValue*scale;
        double dDelt = 0;
        boolean needUpload = false;
        if (dNew > yc_value){
            dDelt = dNew - yc_value;
        }
        else {
            dDelt = yc_value - dNew;
        }
        if (threshod > 0.001 && dDelt > threshod){

            needUpload = true;
        }


        is_valid = true;
        yc_value = dValue*scale;
        fresh_tick = CommonFun.GetTick();

        MyTransYCContainer.getSinTon().freshValue(device_no,yc_no,(float)yc_value,fresh_tick,needUpload);
    }

    public double getValue() {
        return yc_value;
    }



    /*
       @ 函数名称:   toBytes
       @ 说明:      将数据转换成字节数组: 设备号(4bytes)+属性号(2byte)+值(4字节)
       @ 参数:      无
       @ 返回值:    字节数组
       @ 作者:      zxr
       @ 日期:      2024-6-11
    */
    public byte[] toBytes(){

        int    index  = 0;
        MyDevice device =  MyDeviceContainer.getSinTon().getItem(device_no);
        if(device == null){
            return null;
        }

        int nDeviceNO = device_no;
        int nPropertyNO = yc_no;


        byte[] dat    = new byte[15];
        byte[] bytValue = CommonFun.getBytes(yc_value);

        dat[index++] = (byte)((nDeviceNO>>24)&0xFF);               //设备号
        dat[index++] = (byte)((nDeviceNO>>16)&0xFF);
        dat[index++] = (byte)((nDeviceNO>>8)&0xFF);
        dat[index++] = (byte)(nDeviceNO&0xFF);

        dat[index++] = (byte)((nPropertyNO>>8)&0xFF);               //属性号
        dat[index++] = (byte)(nPropertyNO&0xFF);

        for(int i = 0; i <bytValue.length; i++){                   //8个字节的属性值
            dat[index++] = bytValue[i];
        }

        int sum = 0;
        for(int i = 0; i < 14; i++){
            sum += dat[i];
        }
        dat[index++] = (byte)(sum&0xFF);

        return dat;
    }

    public void cal_tick(){

        String sCalFormula = yc_weight;

        if (sCalFormula == null || sCalFormula.length() < 10) {
            return;
        }


        try{

            JSONArray jsonArray = JSONArray.parseArray(sCalFormula);
            float fValue = 0;

            //提取每个计算节点
            for (int i = 0; i < jsonArray.size(); i++) {

                JSONObject jsonObject = jsonArray.getJSONObject(i);
                if (null == jsonObject) {
                    continue;
                }

                int nDev = jsonObject.getIntValue("dev");
                int nYCNO = jsonObject.getIntValue("pro");
                String sCalType = jsonObject.getString("cal");

                MyDevice device = MyDeviceContainer.getSinTon().getItem(nDev);
                if (null == device) {
                    continue;
                }

                MyYC yc = device.getYC(nYCNO);
                if (null == yc) {
                    continue;
                }

                if (sCalType.equals("add")){

                    fValue += yc.getValue();

                } else if (sCalType.equals("sub")) {
                    fValue -= yc.getValue();
                }

            }

            setValue(fValue);
        }
        catch (Exception ex){

        }

    }

    @Override
    public int compareTo(MyYC other) {
        if (this.device_no != other.device_no) {
            return Integer.compare(this.device_no, other.device_no);
        }
        return Integer.compare(this.yc_no, other.yc_no);
    }
}
