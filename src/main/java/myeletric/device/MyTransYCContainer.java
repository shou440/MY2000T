package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;
import myeletric.log.MyLog;

import java.util.ArrayList;
import java.util.List;

public class MyTransYCContainer {

    /**********************************************************************************
     MyYXContainer
     *  1、lst_transyx,遥测转发点表
     *  2、lock,线程同步锁
     *
     ***********************************************************************************/
    List<MyTransYC> lst_transyc= new ArrayList<MyTransYC>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyTransYCContainer sinTon = null;

    public static MyTransYCContainer getSinTon(){
        if(sinTon == null){
            sinTon = new MyTransYCContainer();
        }
        return sinTon;
    }

    /*
      @ 函数名称:   getItem
      @ 说明:      获取遥测转发对象
      @ 参数:      1、nGatherNO，转发网关号
                  2、nTransNO,转发号
      @ 返回值:    通道对象
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public MyTransYC getItem(int nGatherNO,int nTransNO){

        for(int i = 0;i < lst_transyc.size(); i++){
            MyTransYC transYC = lst_transyc.get(i);
            if (null != transYC && transYC.gateway_no == nGatherNO && transYC.trans_no == nTransNO){
                return transYC;
            }
        }
        return null;
    }

    /*
     @ 函数名称:   addItem
     @ 说明:      添加遥测转发对象到集合中
     @ 参数:      1、transYC，遥信转发对象
     @ 返回值:    通道对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public boolean addItem(MyTransYC transYC){

        if (transYC == null || getItem(transYC.gateway_no,transYC.trans_no) != null){
            return false;
        }

        lst_transyc.add(transYC);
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
    public List<MyTransYC> getDeviceTransYCLst(int nGatherNO){

        List<MyTransYC> lst = new ArrayList<>();
        for(int i = 0;i < lst_transyc.size(); i++){
            MyTransYC transYC = lst_transyc.get(i);
            if (null != transYC && transYC.gateway_no == nGatherNO){
                lst.add(transYC);
            }
        }
        return lst;
    }

    /**
     * 获取所有遥测转发数据列表
     * @return 遥测转发列表
     */
    public List<MyTransYC> getAllTransYC() {
        return lst_transyc;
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
                MyTransYC transYC = new MyTransYC();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (transYC.load(jsonObject)){

                        addItem(transYC);

                    }
                }
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载遥测转发数据库文件错误:"+ex.getMessage());
            return false;
        }

        has_loaded = false;

        return true;
    }

    //根据原始的遥测值刷新转发数据
    public void freshValue(int nDev,int nYCNO, float fValue,long lTick,boolean needUpload){



        for(int i = 0;i < lst_transyc.size(); i++){
            MyTransYC transYC = lst_transyc.get(i);
            if (null != transYC
                    && transYC.device_no == nDev
                    && transYC.yc_no == nYCNO){

                transYC.setValue(fValue,lTick,needUpload);

            }
        }

    }

}
