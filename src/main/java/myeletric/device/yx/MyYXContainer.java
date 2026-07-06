package myeletric.device.yx;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.log.MyLog;
import myeletric.manage.RealtimePublisher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MyYXContainer {

    /**********************************************************************************
                                    MyYXContainer
     *  1、map_yx,系统遥信表
     *  2、lst_yx,遥信队列
     *  3、lock，线程同步锁
     *  5、
     *
     ***********************************************************************************/
    private final HashMap<Integer, MyYX> map_yx = new HashMap<Integer,MyYX>();
    List<MyYX> lst_yx= new ArrayList<MyYX>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyYXContainer sinTon = null;

    public static MyYXContainer getSinTon(){
        if(sinTon == null){
            sinTon = new MyYXContainer();
        }
        return sinTon;
    }

    /*
      @ 函数名称:   getItem
      @ 说明:      获取遥信对象
      @ 参数:      1、sChannelType，通道类型
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyYX getItem(int nDevNO,int nYXNO){

        int nYXIndex= (nDevNO<<16)+nYXNO;
        if (map_yx.containsKey(nYXIndex)){
            return map_yx.get(nYXIndex);
        }


        return null;
    }

    /*
     @ 函数名称:   getItem
     @ 说明:      获取遥信对象
     @ 参数:      1、sChannelType，通道类型
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public boolean addItem(MyYX yx){



        if (yx == null || getItem(yx.device_no,yx.yx_no) != null){
            return false;
        }

        int nYXIndex= (yx.device_no<<16)+yx.yx_no;

        //添加到集合中,方便
        map_yx.put(nYXIndex,yx);

        //添加到列表中
        lst_yx.add(yx);

        return true;
    }

    /*
      @ 函数名称:   getAll
      @ 说明:      获取系统的遥信集合
      @ 参数:      无
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public List<MyYX> getAll(){


        return lst_yx;
    }

    /*
      @ 函数名称:   getDeviceYXLst
      @ 说明:      获取遥信对象
      @ 参数:      1、sChannelType，通道类型
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public List<MyYX> getDeviceYXLst(int nDevNO){

        List<MyYX> lst = new ArrayList<>();
        for(int i = 0;i < lst_yx.size(); i++){
            MyYX yx = lst_yx.get(i);
            if (null != yx && yx.device_no == nDevNO){
                lst.add(yx);
            }
        }
        return lst;
    }

    /*
      @ 函数名称:   loadDB
      @ 说明:      从设备的JSON文件中装载设备数据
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
                MyYX yx = new MyYX();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (yx.load(jsonObject)){

                        addItem(yx);

                    }
                }
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载遥信数据库文件错误:"+ex.getMessage());
            return false;
        }

        has_loaded = true;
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
    public  void setYXValue(int nDev,int nYXNO,int nYXValue)
    {
        MyYX yx = getItem(nDev,nYXNO);
        if (yx != null){

            String sMsg = String.format("设置遥信值:设备号%d,遥信号%d,遥信值%d\n",nDev,nYXNO,nYXValue);
            MyLog.getSinTon().log(sMsg);
            yx.setValue(nYXValue);
            
            // 推送遥信数据到Web服务器
            RealtimePublisher.getSinTon().pushYXData(nDev, nYXNO, nYXValue);
        }
    }
    
    /**
     * 获取所有遥信数据列表
     * @return 遥信列表
     */
    public List<MyYX> getAllYX() {
        return lst_yx;
    }


}
