package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.device.yx.MyYX;
import myeletric.log.MyLog;
import myeletric.manage.RealtimePublisher;
import java.util.ArrayList;
import java.util.List;

public class MyYCContainer {

    /**********************************************************************************
     MyYXContainer
     *  1、lst_yc,系统遥测表
     *  2、lock,线程同步锁
     *
     ***********************************************************************************/
    List<MyYC> lst_yc= new ArrayList<MyYC>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyYCContainer sinTon = null;
    List<String> lst_cal = new ArrayList<String>();

    public static MyYCContainer getSinTon(){
        if(sinTon == null){
            sinTon = new MyYCContainer();
        }
        return sinTon;
    }

    /*
      @ 函数名称:   getItem
      @ 说明:      获取遥测对象
      @ 参数:      1、nDevNO，设备号
                  2、nYCNO,遥测号
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyYC getItem(int nDevNO,int nYCNO){

        for(int i = 0;i < lst_yc.size(); i++){
            MyYC yc = lst_yc.get(i);
            if (null != yc && yc.device_no == nDevNO && yc.yc_no == nYCNO){
                return yc;
            }
        }
        return null;
    }

    /*
     @ 函数名称:   getItem
     @ 说明:      获取遥测对象
     @ 参数:      1、nDevNO，设备号
                 2、nYCNO,遥测号
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public List<MyYC> getAll() {

        return lst_yc;
    }

    /*
     @ 函数名称:   getItem
     @ 说明:      获取遥测对象
     @ 参数:      1、sChannelType，通道类型
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public boolean addItem(MyYC yc){

        if (yc == null || getItem(yc.device_no,yc.yc_no) != null){
            return false;
        }

        lst_yc.add(yc);
        return true;
    }

    /*
      @ 函数名称:   getDeviceYCLst
      @ 说明:      获取一个设备的所有遥测
      @ 参数:      1、nDevNO，设备号
      @ 返回值:    遥测列表
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public List<MyYC> getDeviceYCLst(int nDevNO){

        List<MyYC> lst = new ArrayList<>();
        for(int i = 0;i < lst_yc.size(); i++){
            MyYC yc = lst_yc.get(i);
            if (null != yc && yc.device_no == nDevNO){
                lst.add(yc);
            }
        }
        return lst;
    }

    /*
      @ 函数名称:   loadDB
      @ 说明:      从设备的JSON文件中装载遥测数据
      @ 参数:      1、sFile，文件名称，含路径
      @ 返回值:    true:装载成功,false:装载失败
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  boolean loadDB(String sFile)
    {

        try{

            MyLog.getSinTon().log("start load yc!\n");

            String sContent = CommonFun.readFileByLines(sFile);
            JSONArray jsonArr = JSONArray.parseArray(sContent);
            for(int i = 0; i < jsonArr.size(); i++){
                MyYC yc = new MyYC();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (yc.load(jsonObject)){

                        //检查设备是否存在
                        MyDevice device = MyDeviceContainer.getSinTon().getItem(yc.device_no);
                        if (null != device){
                            addItem(yc);
                        }

                    }
                }
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("load yc exception: "+ex.getMessage()+"\n");
           // MyLog.getSinTon().log("装载遥测数据库文件错误:"+ex.getMessage());
            return false;
        }

        has_loaded = true;
        return true;
    }

    /*
      @ 函数名称:   loadCalYC
      @ 说明:      从配置文件中装置配置遥测
      @ 参数:      1、sFile，文件名称，含路径
      @ 返回值:    true:装载成功,false:装载失败
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  boolean loadCalYC(String sFile)
    {

        try{
            lst_cal = CommonFun.readFileLinesList(sFile);
        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载计算遥测文件错误:"+ex.getMessage());
            return false;
        }

        return true;
    }

    /*
      @ 函数名称:   getItemsByChannel
      @ 说明:      通过通道号获取设备
      @ 参数:      1、nChannelNO，通道号
      @ 返回值:    返回通道下的设备列表
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  void setYCValue(int nDev,int nYCNO,float fYCValue)
    {

        MyYC yc = getItem(nDev,nYCNO);
        if (yc != null){

            yc.setValue(fYCValue);
            
            // 推送遥测数据到Web服务器
            RealtimePublisher.getSinTon().pushYCData(nDev, nYCNO, (float)yc.yc_value);
        }
    }

    /*
      @ 函数名称:   getYCValue
      @ 说明:      获取设备遥测数据
      @ 参数:      1、nChannelNO，通道号
      @ 返回值:    返回通道下的设备列表
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  float getYCValue(int nDev,int nYCNO)
    {
        MyYC yc = getItem(nDev,nYCNO);
        if (yc != null){
            float fValue = (float)yc.getValue();
             return fValue;
        }

        return 0.0f;
    }
    
    /**
     * 获取所有遥测数据列表
     * @return 遥测列表
     */
    public List<MyYC> getAllYC() {
        return lst_yc;
    }


}
