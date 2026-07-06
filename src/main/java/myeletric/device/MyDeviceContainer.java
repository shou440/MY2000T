package myeletric.device;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import myeletric.channel.MyChannelContainer;
import myeletric.common.utils.CommonFun;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGather;
import myeletric.gather.MyGatherContainer;
import myeletric.log.MyLog;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JseMathLib;
import org.luaj.vm2.lib.jse.JsePlatform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MyDeviceContainer {

   /**********************************************************************************
                                MyDeviceContainer
     *  1、map_device,设备容器
     *  2、map_device,设备名映射表
     *  3、lst_device,设备列表，用于快速进行遍历操作
     *  4、lock，线程同步锁
     *  5、globals
             *
      ***********************************************************************************/
    private final HashMap<Integer,MyDevice> map_device = new HashMap<Integer,MyDevice>();
    List<MyDevice> lst_device= new ArrayList<MyDevice>();
    private final Object lock = new Object();
    public boolean has_loaded = false;
    public static MyDeviceContainer sinTon = null;
    private Globals globals = null;
    protected  LuaValue lua_obj = LuaValue.NIL;
    protected  LuaValue cal_tick_fun = LuaValue.NIL;
    protected  LuaValue fun_OnSetParam = LuaValue.NIL;
    protected  LuaValue init_func = LuaValue.NIL;
    public MyCalThread thread_cal = null;
    public int param_no = 0;
    public float param_value = 0.0f;
    public float total_P = 0.0f;
    public float total_Q = 0.0f;
    public float total_caption = 0.0f;

    /*
       @ 函数名称:   getSinTon
       @ 说明:      获取单件对象
       @ 参数:      无
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public static  MyDeviceContainer getSinTon(){

        if(sinTon == null){
            sinTon = new MyDeviceContainer();
        }

        return sinTon;
    }

    /*
       @ 函数名称:   getSinTon
       @ 说明:      获取单件对象
       @ 参数:      无
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public   void settotal(float fTotalP, float fTotalQ,float fTotalCaption){

        total_P = fTotalP;
        total_Q = fTotalQ;
        total_caption = fTotalCaption;

       // String sMsg = String.format("set total P Q caption:%f,%f,%f\n",total_P,total_Q,total_caption);
       // MyLog.getSinTon().log(sMsg);
    }

    /*
       @ 函数名称:   getItem
       @ 说明:      获取设备对象
       @ 参数:      1、nDeviceNO，设备号
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public  MyDevice getItem(int nDeviceNO)
    {
        synchronized (lock)
        {
            try {

                int oo = 0;
                if(nDeviceNO == 128){
                    oo = 0;
                }

                for(int i = 0; i < lst_device.size(); i++)
                {
                    MyDevice device = lst_device.get(i);

                    if (i > 125){
                        oo = 1;
                    }

                    int nNO = device.device_no;
                    if (null != device && nNO == nDeviceNO)
                    {
                        return device;
                    }
                }
                return null;
            }
            catch (Exception ex)
            {
                return  null;
            }
        }
    }
    /*
       @ 函数名称:   addItem
       @ 说明:      添加设备到容器
       @ 参数:      1、device，设备
       @ 返回值:    true:成功,false:失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public  boolean addItem(MyDevice device)
    {
        synchronized (lock){

            if (null == device){
                return false;
            }

            if (!map_device.containsKey(device.device_no)){
                map_device.put(device.device_no,device);
                lst_device.add(device);
                return true;
            }else{
                MyLog.getSinTon().log("添加的设备号重复!\n");
                return false;
            }

        }

    }

    /*
      @ 函数名称:   addItem
      @ 说明:      添加设备到容器
      @ 参数:      1、device，设备
      @ 返回值:    true:成功,false:失败
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  boolean delItem(int nDeviceNO)
    {
        synchronized (lock){

            if (!map_device.containsKey(nDeviceNO)){
                return false;
            }
            map_device.remove(nDeviceNO);
            for (MyDevice device : lst_device){
                if (device.device_no == nDeviceNO){
                    lst_device.remove(device);
                    return true;
                }
            }
        }
        return false;
    }

    /*
    @ 函数名称:   loadLua
    @ 说明:      装载Lua环境
    @ 参数:      无
    @ 返回值:    采集器容器单件对象
    @ 作者:      zxr
    @ 日期:      2026-3-21
  */
    public boolean  loadLua(){



        String luaFile = "cal.lua";
        if (null == luaFile || luaFile.isEmpty() || luaFile.equals("")){
            return false;
        }

        try{
            // 1. 创建Lua运行环境
            globals = JsePlatform.standardGlobals();
            globals.load(new JseMathLib());

            //设置全局变量
            LuaValue luaObj = CoerceJavaToLua.coerce(this);
            LuaValue luaYXContainer = CoerceJavaToLua.coerce(MyYXContainer.getSinTon());
            LuaValue luaYCContainer = CoerceJavaToLua.coerce(MyYCContainer.getSinTon());
            LuaValue luaDevContainer = CoerceJavaToLua.coerce(MyDeviceContainer.getSinTon());
            LuaValue luaChannelContainer = CoerceJavaToLua.coerce(MyChannelContainer.getSinTon());
            LuaValue luaGatherContainer = CoerceJavaToLua.coerce(MyGatherContainer.getSinTon());

            globals.set("gather", luaObj);
            globals.set("yxcontainer", luaYXContainer);
            globals.set("yccontainer", luaYCContainer);
            globals.set("devcontainer", luaDevContainer);
            globals.set("channelcontainer", luaChannelContainer);
            globals.set("gathercontainer", luaGatherContainer);

            // 2. 加载并执行Lua脚本文件
            globals.loadfile(luaFile).call();


            // 2. 获取 Lua 中的对象（全局 table）
            lua_obj = globals.get("DevScript");

            //获取polling函数
            cal_tick_fun = lua_obj.get("caltick");

            //定值设置回调函数
            fun_OnSetParam = lua_obj.get("onparamset");

            //初始化函数
            init_func = lua_obj.get("init");



        }
        catch (Exception ex){
            MyLog.getSinTon().log(ex.getMessage());
            return  false;
        }

        return true;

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
                MyDevice device = new MyDevice();
                JSONObject jsonObject = jsonArr.getJSONObject(i);
                if (null != jsonObject){
                    if (device.loadDB(jsonObject)){

                        if (addItem(device)){    //添加成功后创建采集器
                            MyGatherContainer.getSinTon().createGather(device);
                        }
                    }
                }
            }

            loadLua();

        }
        catch (Exception ex){
            MyLog.getSinTon().log("装载设备数据库文件错误:"+ex.getMessage());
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
    public  ArrayList getItemsByChannel(int nChannelNO)
    {
        ArrayList lst = new ArrayList();
        synchronized (lock){

            for (MyDevice device : lst_device){
                if (device.channel_no == nChannelNO){
                    lst.add(device);

                }
            }
        }
        return lst;
    }

    /*
      @ 函数名称:   calFun
      @ 说明:      计算回调脚本
      @ 参数:
      @ 返回值:    返回通道下的设备列表
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  void calFun()
    {

        try{
            if (null != init_func)
            {
                if (init_func != LuaValue.NIL){
                    init_func.call();
                    
                }
            }
        }
        catch (Exception ex){

        }


        while(true){

            try{

                Thread.sleep(1000);

                if (cal_tick_fun != LuaValue.NIL){
                    cal_tick_fun.call(lua_obj);
                }

            }
            catch (Exception ex){

                String sErr  = ex.getMessage();
                MyLog.getSinTon().log("cal fun exception:"+sErr+"\n");

            }

        }
    }

    /*
     @ 函数名称:   onParamset
     @ 说明:      定值设置
     @ 参数:
     @ 返回值:    返回通道下的设备列表
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public  void onParamset(int nParamNO,float fValue)
    {

        String sMsg1 = String.format("定值%d:%f\n",nParamNO,fValue);
        System.out.println(sMsg1);

        if (LuaValue.NIL != fun_OnSetParam){

            String sMsg = String.format("on Received on ParamSet,paramNO:%d,paramValue:%f\n", nParamNO, fValue);
            MyLog.getSinTon().log(sMsg);

            try{
                LuaValue paramNOObj = LuaValue.valueOf(nParamNO);
                LuaValue valueObj = LuaValue.valueOf(fValue);
                fun_OnSetParam.call(lua_obj,paramNOObj,valueObj);
                param_no = nParamNO;
                param_value = fValue;
            }
            catch (Exception ex){

                MyLog.getSinTon().log("lua exception:"+ex.getMessage()+"\n");
            }
        }
        else{
            System.out.println("未注册onSetParam\n");
        }
    }


    /*
     @ 函数名称:   startCal
     @ 说明:      计算回调脚本
     @ 参数:
     @ 返回值:    返回通道下的设备列表
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public void startCal(){

        thread_cal = new MyCalThread();
        thread_cal.start();
    }

}
