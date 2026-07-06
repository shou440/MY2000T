package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.log.MyLog;

import java.util.ArrayList;
import java.util.List;

public class MyTransYXContainer {
    /**********************************************************************************
     MyYXContainer
     *  1、lst_transyx,遥信转发点表
     *  2、lock,线程同步锁
     *
     ***********************************************************************************/
    List<MyTransYX> lst_transyx= new ArrayList<MyTransYX>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyTransYXContainer sinTon = null;

    public static MyTransYXContainer getSinTon(){
        if(sinTon == null){
            sinTon = new MyTransYXContainer();
        }
        return sinTon;
    }

    /*
      @ 函数名称:   getItem
      @ 说明:      获取遥信转发对象
      @ 参数:      1、nGatherNO，转发网关号
                  2、nTransNO,转发号
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyTransYX getItem(int nGatherNO,int nTransNO){

        for(int i = 0;i < lst_transyx.size(); i++){
            MyTransYX transYX = lst_transyx.get(i);
            if (null != transYX && transYX.gateway_no == nGatherNO && transYX.trans_no == nTransNO){
                return transYX;
            }
        }
        return null;
    }

    /*
     @ 函数名称:   addItem
     @ 说明:      添加遥信转发对象到集合中
     @ 参数:      1、transYX，遥信转发对象
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public boolean addItem(MyTransYX transYX){

        if (transYX == null || getItem(transYX.gateway_no,transYX.trans_no) != null){
            return false;
        }

        lst_transyx.add(transYX);
        return true;
    }

    /*
      @ 函数名称:   getDeviceTransYXLst
      @ 说明:      获取一个设备的遥信转发列表
      @ 参数:      1、nGatherNO，转发网关设备号
      @ 返回值:    遥信转发列表
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public List<MyTransYX> getDeviceTransYXLst(int nGatherNO){

        List<MyTransYX> lst = new ArrayList<>();
        for(int i = 0;i < lst_transyx.size(); i++){
            MyTransYX transYX = lst_transyx.get(i);
            if (null != transYX && transYX.gateway_no == nGatherNO){
                lst.add(transYX);
            }
        }
        return lst;
    }

    /**
     * 获取所有遥信转发数据列表
     * @return 遥信转发列表
     */
    public List<MyTransYX> getAllTransYX() {
        return lst_transyx;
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
                MyTransYX transYX = new MyTransYX();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (transYX.load(jsonObject)){

                        addItem(transYX);

                    }
                }
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载遥信转发数据库文件错误:"+ex.getMessage());
            return false;
        }

       has_loaded = true;

        return true;
    }

    //根据原始的遥测值刷新转发数据
    public void freshValue(int nDev,int nYXNO, int nYXValue){



        for(int i = 0;i < lst_transyx.size(); i++){
            MyTransYX transYX = lst_transyx.get(i);
            if (null != transYX
                    && transYX.device_no == nDev
                    && transYX.yx_no == nYXNO){

                transYX.setValue(nYXValue);
                
                // 根据is_reserve决定是否取反
                int sendValue = transYX.yx_value;
                if (transYX.is_reserve) {
                    sendValue = transYX.yx_value == 0 ? 1 : 0;
                }
                
                // 推送转发遥信值到Web服务器
                myeletric.manage.RealtimePublisher.getSinTon().pushTransYXData(
                    transYX.gateway_no, 
                    transYX.trans_no, 
                    sendValue
                );

            }
        }

    }
}
