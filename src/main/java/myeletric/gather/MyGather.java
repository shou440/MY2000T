package myeletric.gather;

import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.command.MyCommand;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyDeviceContainer;
import myeletric.device.MyYCContainer;
import myeletric.device.yx.MyYXContainer;
import myeletric.log.MyLog;
import org.joda.time.DateTime;
import org.luaj.vm2.Globals;
import org.luaj.vm2.Lua;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JsePlatform;
import org.luaj.vm2.Globals;
import org.luaj.vm2.lib.*;
import org.luaj.vm2.lib.jse.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class MyGather {

    public final static int GATHER_STATE_INIT                  = 0x00;       //采集器状态:初始化状态
    public final static int GATHER_STATE_IDEL                  = 0x01;       //采集器状态:休眠状态
    public final static int GATHER_STATE_TICK                  = 0x02;      //采集器状态:发送会话
    public final static int GATHER_STATE_WAIT                  = 0x03;      //采集器状态:等待下位机响应


    /*******************************************************************************************************************************************************
     *                 数据定义
     *
     *  1 gateway_device,网关关联的设备
     *  2、cur_sub_device，当前的子设备
     *  2 gather_state,数据采集器的状态
     *  3 last_callall_tick,上次总召数据时间
     *  4 m_nRetryTimes,重试连接次数
     *  5 last_send_tick,上次发送数据的Tick
     *  6 m_bSleep,当前是否休眠，用于低速通讯设备
     *  7 cur_command,当前正在执行的命令
     *  8 queue_command,采集命令缓冲
     *  9 queue_new_subdevice,新挂接的网关子设备
     *  10 m_bActive,是否激活，不激活的可以休息，降低系统的负载
     *  11 subdevice_lock,存取子设备的线程同步锁
     *  12 globals,Lua环境
     *  13 funPolling,Lua脚本的轮询回调函数
     *  14 onreceived,Lua脚本的数据接收回调函数
     *  15 onyksel，Lua的遥控选择函数
     *  16 onykcommit,Lua的遥控
     *  17、polling_time_out，轮询超时，超时则下一个
     ***************************************************************************************************************************************/
    protected  int           channel_no   = 0;
    protected  int           gather_state = GATHER_STATE_IDEL;
    protected  int           last_callall_tick = 0;
    protected  int           m_nRetryTimes = 0;
    protected  int           max_retry_times = 1;
    protected  int           last_send_tick = 0;
    protected  int           last_rec_tick = 0;
    protected  boolean       m_bSleep = false;
    protected  MyDevice      device = null;
    protected  boolean       on_line = false;
    protected  LinkedBlockingQueue<byte[]> queue_rec = new LinkedBlockingQueue<byte[]>();
    protected  LinkedBlockingQueue<MyCommand> queue_command = new LinkedBlockingQueue<MyCommand>();
    protected  boolean m_bConnected = false;
    protected  MyCommand cur_command = null;
    protected  MyChannel channel = null;
    private    Globals globals = null;
    protected  String lua_script = "";
    protected  LuaValue lua_obj = LuaValue.NIL;
    protected  LuaValue fun_init = LuaValue.NIL;
    protected  LuaValue fun_polling = LuaValue.NIL;
    protected  LuaValue fun_OnRec = LuaValue.NIL;
    protected  LuaValue fun_OnYKSel = LuaValue.NIL;
    protected  LuaValue fun_OnSetParam = LuaValue.NIL;
    protected  LuaValue call_back = LuaValue.NIL;
    protected HashMap<String,LuaValue> map_func  = new HashMap<String, LuaValue>();

    protected  LuaValue fun_OnYKCommit = LuaValue.NIL;
    protected  boolean has_loadLua = false;
    protected  long    last_polling_tick = 0;
    protected  int     polling_time_out = 1500;
    protected  int     last_callTick = 0;

    public MyGather(MyDevice deviceInfo) {
        this.device = deviceInfo;

        if (null != deviceInfo) {
            MyChannel channel1 = MyChannelContainer.getSinTon().getItem(deviceInfo.channel_no);
            if (null != channel1) {
                channel = channel1;
            }
        }
    }

    public int getState(){
        return gather_state;
    }


    /*
     @ 函数名称:   loadLua
     @ 说明:      装载Lua环境
     @ 参数:      无
     @ 返回值:    采集器容器单件对象
     @ 作者:      zxr
     @ 日期:      2026-3-21
   */
    public LuaValue  getLuaFunction(String sFunc) {

        if (map_func.containsKey(sFunc)) {
            return map_func.get(sFunc);
        }

        return null;
    }

    /*
        @ 函数名称:   loadLua
        @ 说明:      装载Lua环境
        @ 参数:      无
        @ 返回值:    采集器容器单件对象
        @ 作者:      zxr
        @ 日期:      2026-3-21
      */
    public void  addLuaFunction(String sFunc, LuaValue fun) {

        if (map_func.containsKey(sFunc)) {
            return ;
        }

        map_func.put(sFunc,fun);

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

        if (null == device){
            return false;
        }

        String luaFile = device.lua_file;
        if (null == luaFile || luaFile.isEmpty() || luaFile.equals("")){
            return false;
        }

        try{
            // 1. 创建Lua运行环境
            globals = JsePlatform.standardGlobals();
            globals.load(new JseMathLib());

            //设置全局变量
            LuaValue luaObj = CoerceJavaToLua.coerce(this);
            LuaValue luadevice = CoerceJavaToLua.coerce(device);
            LuaValue luaYXContainer = CoerceJavaToLua.coerce(MyYXContainer.getSinTon());
            LuaValue luaYCContainer = CoerceJavaToLua.coerce(MyYCContainer.getSinTon());
            LuaValue luaDevContainer = CoerceJavaToLua.coerce(MyDeviceContainer.getSinTon());
            LuaValue luaGatherContainer = CoerceJavaToLua.coerce(MyGatherContainer.getSinTon());
            globals.set("gather", luaObj);
            globals.set("device", luadevice);
            globals.set("yxcontainer", luaYXContainer);
            globals.set("yccontainer", luaYCContainer);
            globals.set("devcontainer", luaDevContainer);
            globals.set("gathercontainer", luaGatherContainer);

            // 2. 加载并执行Lua脚本文件
            globals.loadfile(luaFile).call();
            globals.load(lua_script).call();

            // 2. 获取 Lua 中的对象（全局 table）
            lua_obj = globals.get("DevScript");

            // 3. 调用Lua中的初始化函数
            fun_init = lua_obj.get("init");
            LuaValue result = fun_init.call(lua_obj);

            //获取polling函数
            fun_polling = lua_obj.get("polling");

            //获取接收函数
            fun_OnRec = lua_obj.get("onreceived");

            //获取遥控回调函数
            fun_OnYKSel = lua_obj.get("onyksel");

            //获取遥控执行回调函数
            fun_OnYKCommit = lua_obj.get("onykcommit");

            //设置定值参数
            fun_OnSetParam = lua_obj.get("onsetparam");

            has_loadLua = true;
        }
        catch (Exception ex){
            MyLog.getSinTon().log(ex.getMessage());
            return  false;
        }

        return true;

    }

     /*
    @ 函数名称:   onSetParam
    @ 说明:      定值参数回调函数
    @ 参数:      无
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */

    public void onSetParam(int nParamNO,float fValue) {


        String sMsg1 = String.format("定值%d:%f\n",nParamNO,fValue);
        System.out.println(sMsg1);

        if (LuaValue.NIL != fun_OnSetParam){

            String sMsg = String.format("on Received on ParamSet,paramNO:%d,paramValue:%f\n", nParamNO, fValue);
            MyLog.getSinTon().log(sMsg);

            try{
                LuaValue paramNOObj = LuaValue.valueOf(nParamNO);
                LuaValue valueObj = LuaValue.valueOf(fValue);
                fun_OnSetParam.call(lua_obj,paramNOObj,valueObj);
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
    @ 函数名称:   fetchNewCommand
    @ 说明:      获取网关新的命令
    @ 参数:      无
    @ 返回值:    缓冲队列中新的命令
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */

    public MyCommand fetchNewCommand() {

        if (queue_command.size() > 0){

            try{
                MyCommand cmd = queue_command.poll();
                return cmd;
            }
            catch (Exception ex){

            }
        }
        return null;
    }

    /*
        @ 函数名称:   onConnect
        @ 说明:      数据接收函数
        @ 参数:      无
        @ 返回值:    true:连接成功,false:连接失败
        @ 作者:      zxr
        @ 日期:      2026-3-21
   */
    public void onConnected() {
        m_bConnected = true;
    }

    /*
       @ 函数名称:   onDisconnect
       @ 说明:      数据接收函数
       @ 参数:      无
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2026-3-21
  */
    public void onDisconnect() {

    }

    //发送数据
    public void sendData( Object obj){


        if (null != channel && device !=null){

            channel.sendData(device.device_no,obj);
        }
    }

    //发送数据,带回调函数，收到以后调用此函数
    public void sendData( byte[] obj,String callBack){

        LuaValue fun = lua_obj.get(callBack);
        if (null != fun){
            addLuaFunction(callBack,fun);
            call_back = fun;
        }
        else{
            call_back = null;
        }

        if (null != channel && device !=null){
            channel.sendData(device.device_no,obj);
        }
    }

    //接收数据回调函数
    public void onBypassReceived(Object obj) {
    }
        //接收数据回调函数
    public void onReceived(Object obj){

        gather_state = GATHER_STATE_IDEL;



        try{


            if (null == fun_OnRec){
                return;
            }

            byte[] rec = (byte[])obj;
            if (null ==  rec || rec.length ==0){
                return;
            }

            LuaValue recObj = LuaValue.valueOf(rec);

            if (call_back != null){
                call_back.call(lua_obj,recObj);
            }
            //fun_OnRec.call(lua_obj,recObj);
            last_polling_tick = CommonFun.GetMsTick();
        }
        catch (Exception ex){

        }

    }

    //发送数据成功回调函数
    public void onSent(){

    }

    //判断采集器是否空闲
    public boolean IsIdel(){

        if (gather_state == GATHER_STATE_IDEL){
            return true;
        }

        return false;
    }

    //判断采集器是否有插入命令
    public boolean hasCmd(){

        if (queue_command.size() > 0){
            return true;
        }

        return false;
    }

    //判断是否成功加载脚本
    public boolean hasLoadLua(){
        return has_loadLua;
    }

    //返回设备对象
    public MyDevice getDevice() {
        return device;
    }

    //复位采集器的状态
    public void resetGatherState(){
        gather_state  = GATHER_STATE_TICK;
        last_polling_tick = CommonFun.GetMsTick();
        m_nRetryTimes = 0;

    }


    //状态机函数:轮询状态
    public void gatherstate_tick(){

        //判断是否已经加载脚本，没加载则加载
        if (fun_polling != LuaValue.NIL){
            try{
                fun_polling.call(lua_obj);
                last_polling_tick = CommonFun.GetMsTick();

            }
            catch (Exception ex){

            }
        }

        gather_state = GATHER_STATE_WAIT;
    }

    //状态机函数:等待响应状态
    public void gatherstate_wait(){

        long lGap = CommonFun.GetMsGap(last_polling_tick);
        if (lGap > polling_time_out){

            if (m_nRetryTimes >= max_retry_times){
                m_nRetryTimes = 0;
                gather_state = GATHER_STATE_IDEL;
                last_polling_tick = CommonFun.GetMsTick();
            }
            else{
                m_nRetryTimes++;
                gather_state = GATHER_STATE_TICK;
                last_polling_tick = CommonFun.GetMsTick();
            }
        }
    }

    //回调函数
    public void luaTick()
    {
        //检查脚本是否装载成功
        if (!has_loadLua){
            return;
        }

        switch (gather_state){

            case GATHER_STATE_TICK:{
                gatherstate_tick();
                break;
            }
            case GATHER_STATE_WAIT:
            {
                gatherstate_wait();
                break;
            }
        }
    }

    public void callTick() {

    }
}
