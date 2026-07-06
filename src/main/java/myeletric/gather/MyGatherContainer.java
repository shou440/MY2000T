package myeletric.gather;

import myeletric.channel.MyChannelContainer;
import myeletric.device.MyDevice;
import myeletric.gather.iec104sub.MyIEC104Gather;
import myeletric.gather.iec104trans.MyIEC104TransGather;
import myeletric.gather.modbus.MyBypassGather;
import myeletric.gather.modbus.MyModbusGather;
import myeletric.gather.modbus.MyModbusTransGather;
import myeletric.gather.mqtt.MyMqttSlaveGather;
import myeletric.gather.mqtt.MyMqttTransGather;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JsePlatform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

//数据网关容器对象
public class MyGatherContainer {

    /**********************************************************************************
                        MyGatherContainer(采集器容器)
     *  1、map_device,设备容器
     *  2、map_device,设备名映射表
     *  3、lst_device,设备列表，用于快速进行遍历操作
     *  4、lock，线程同步锁
     *  5、globals,lua脚本的全局对象
     *
     ***********************************************************************************/
    private final HashMap<Integer, MyGather> map_gather = new HashMap<Integer,MyGather>();
    List<MyGather> gather_lst= new ArrayList<MyGather>();
    private final Object lock = new Object();
    public static MyGatherContainer sinTon = null;

    private Globals globals = null;

    /*
       @ 函数名称:   getSinTon
       @ 说明:      获取单件对象
       @ 参数:      无
       @ 返回值:    采集器容器单件对象
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public static  MyGatherContainer getSinTon(){

        if(sinTon == null){
            sinTon = new MyGatherContainer();
        }

        return sinTon;
    }



    /*
    @ 函数名称:   addItem
    @ 说明:      添加设备到容器
    @ 参数:      1、device，设备
    @ 返回值:    true:成功,false:失败
    @ 作者:      zxr
    @ 日期:      2026-3-21
  */
    public  MyGather getItem(int nGather)
    {

        synchronized (lock){


            if (map_gather.containsKey(nGather)){
                MyGather gather =  map_gather.get(nGather);
                return  gather;
            }

        }
        return null;
    }

    /*
    @ 函数名称:   addItem
    @ 说明:      添加设备到容器
    @ 参数:      1、device，设备
    @ 返回值:    true:成功,false:失败
    @ 作者:      zxr
    @ 日期:      2026-3-21
  */
    public  void onParam(int nGather,int nParamNO,float fParamValue)
    {

       MyGather gather = getItem(nGather);
       if (gather != null){
           gather.onSetParam(nParamNO,fParamValue);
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
    public  boolean addItem(MyGather gather)
    {
        if (gather == null || gather.device == null) {
            return  false;
        }
        synchronized (lock){

            if (!map_gather.containsKey(gather.device.device_no)){     //添加到系统容器中
                map_gather.put(gather.device.device_no,gather);
                gather_lst.add(gather);
                return  true;
            }

            return false;


        }

    }

    /*
      @ 函数名称:   delItem
      @ 说明:      删除采集器
      @ 参数:      1、device，设备
      @ 返回值:    true:成功,false:失败
      @ 作者:      zxr
      @ 日期:      2026-3-21
    */
    public  boolean delItem(int nDeviceNO)
    {
        synchronized (lock){

            if (!map_gather.containsKey(nDeviceNO)){
                return false;
            }
            map_gather.remove(nDeviceNO);
            for (MyGather gather : gather_lst){
                if (gather.device.device_no == nDeviceNO){
                    gather_lst.remove(gather);
                    return true;
                }
            }
        }
        return false;
    }

    /*
       @ 函数名称:   createGather
       @ 说明:      根据数据库创建采集器,然后将采集器绑定到指定的通道中
       @ 参数:      无
       @ 返回值:    采集器容器单件对象
       @ 作者:      zxr
       @ 日期:      2026-3-21
     */
    public void  createGather(MyDevice device){

        if (null == device || device.protocal == null|| device.protocal.equals("")){
            return;
        }

        MyGather gather = null;
        String sProtocal = device.protocal.toLowerCase();

        //根据规约创建数据网关
        if (sProtocal.equals("iec104slave") || sProtocal.equals("iec104")){
             gather = new MyIEC104Gather(device);
        }
        else if (sProtocal.equals("modbus")){
            gather = new MyModbusGather(device);
        }
        else if (sProtocal.equals("mqttslave")){
            gather = new MyMqttSlaveGather(device);
        }
        else if (sProtocal.equals("mqtttrans")){
            gather = new MyMqttTransGather(device);
        }
        else if (sProtocal.equals("bypass")) {
            gather = new MyBypassGather(device);
        }
        else if (sProtocal.equals("modbustrans")) {
            gather = new MyModbusTransGather(device);
        }
        else if (sProtocal.equals("iec104master")) {
            gather = new MyIEC104TransGather(device);
        }
        else {
            gather = new MyGather(device);
        }

        //加到系统容器中,然后注册到通道中
        if (null != gather &&  addItem(gather)){

            gather.loadLua();
        }

    }
}
