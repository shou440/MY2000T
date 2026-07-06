package myeletric;

import myeletric.channel.MyChannelContainer;
import myeletric.device.*;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGatherContainer;
import myeletric.log.MyLog;
import myeletric.manage.ManageStub;
import myeletric.manage.RealtimePublisher;
import myeletric.manage.mqtt.MyMqttStub;
import myeletric.wdt.MyWdt;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JsePlatform;

public class Main {
    public static void main(String[] args) {

        //提取输入参数
        int nDebugChannelNO = 1;
        try{
            nDebugChannelNO = Integer.parseInt(args[0]);
            System.out.println("debug channel"+nDebugChannelNO);
        }
        catch (Exception ex){

        }

        //装载通道数据，启动通道
        if (!MyChannelContainer.getSinTon().loadDB("config/channel.json")){
            MyLog.getSinTon().log("读取通道数据错误!");
            return;
        }
        MyLog.getSinTon().log("load channel success!\n");

        //装载设备数据
        if (!MyDeviceContainer.getSinTon().loadDB("config/device.json")){
            MyLog.getSinTon().log("读取设备数据错误!");
            return;
        }
        MyLog.getSinTon().log("load device success!\n");

        //装置遥信数据
        if(!MyYXContainer.getSinTon().loadDB("config/yx.json")){
            MyLog.getSinTon().log("读取遥信数据错误!");
            return;
        }

        MyLog.getSinTon().log("load yx success!\n");

        //装置遥测数据
        if(!MyYCContainer.getSinTon().loadDB("config/yc.json")){
            MyLog.getSinTon().log("读取遥测数据错误!");
            return;
        }
        MyLog.getSinTon().log("load yc success!\n");

        //装载遥控数据
        if (!MyYKContainer.getSinTon().loadDB("config/yk.json")){
            MyLog.getSinTon().log("读取遥控数据错误!");
            return;
        }
        MyLog.getSinTon().log("load yk success!\n");


        //装载遥信转发数据
        if (!MyTransYXContainer.getSinTon().loadDB("config/transyx.json")){
            MyLog.getSinTon().log("读取转发遥信数据错误!");
            return;
        }
        MyLog.getSinTon().log("load transyx success!\n");


        //装载遥测转发数据
        if (!MyTransYCContainer.getSinTon().loadDB("config/transyc.json")){
            MyLog.getSinTon().log("读取转发遥测数据错误!");
            return;
        }

        MyLog.getSinTon().log("load transyc success!\n");

        //启动报文调试
        MyLog.getSinTon().setControlDebugChannel(nDebugChannelNO);
        MyLog.getSinTon().start();

        MyLog.getSinTon().log("load db success,start debug code!\n");

        //启动通道
        MyChannelContainer.getSinTon().start();

        //启动管理通道
        MyMqttStub.getSinTon().start();

        //启动计算线程
        MyDeviceContainer.getSinTon().startCal();

        //启动看门狗
        MyWdt.getSinTon().start();
        
        //启动实时数据推送服务
        RealtimePublisher.getSinTon().start("http://localhost:3000");

        System.out.println("start ok\n");



    }
}