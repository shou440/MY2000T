package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.log.MyLog;

import java.util.ArrayList;
import java.util.List;

public class MyYKContainer {

    /**********************************************************************************
     MyYXContainer
     *  1、lst_yc,系统遥测表
     *  2、lock,线程同步锁
     *
     ***********************************************************************************/
    List<MyYK> lst_yk= new ArrayList<MyYK>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyYKContainer sinTon = null;

    public static MyYKContainer getSinTon(){
        if(sinTon == null){
            sinTon = new MyYKContainer();
        }
        return sinTon;
    }

    /*
      @ 函数名称:   getItem
      @ 说明:      获取遥控对象
      @ 参数:      1、nDevNO，设备号
                  2、nYKNO,遥控号
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyYK getItem(int nDevNO,int nYKNO){

        for(int i = 0;i < lst_yk.size(); i++){
            MyYK yk = lst_yk.get(i);
            if (null != yk && yk.device_no == nDevNO && yk.yk_no == nYKNO){
                return yk;
            }
        }
        return null;
    }

    /*
     @ 函数名称:   getItem
     @ 说明:      获取遥控对象
     @ 参数:      1、sChannelType，通道类型
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public boolean addItem(MyYK yk){

        if (yk == null || getItem(yk.device_no,yk.yk_no) != null){
            return false;
        }

        lst_yk.add(yk);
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
    public List<MyYK> getDeviceYKLst(int nDevNO){

        List<MyYK> lst = new ArrayList<>();
        for(int i = 0;i < lst_yk.size(); i++){
            MyYK yk = lst_yk.get(i);
            if (null != yk && yk.device_no == nDevNO){
                lst.add(yk);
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

            String sContent = CommonFun.readFileByLines(sFile);
            JSONArray jsonArr = JSONArray.parseArray(sContent);
            for(int i = 0; i < jsonArr.size(); i++){
                MyYK yk = new MyYK();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (yk.loadDB(jsonObject)){

                        addItem(yk);

                    }
                }
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载遥控数据库文件错误:"+ex.getMessage());
            return false;
        }

        has_loaded = true;
        return true;
    }
}
