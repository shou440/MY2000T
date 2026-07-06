package myeletric.log;

import myeletric.channel.MyChannelContainer;
import myeletric.channel.serial.MySerialData;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyDeviceContainer;
import myeletric.manage.ManageStub;
import myeletric.manage.RealtimePublisher;
import org.joda.time.DateTime;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class MyLog {

    /**********************************************************************************
     MyDeviceContainer
     *  1、map_device,设备容器
     *  2、map_device,设备名映射表
     *  3、lst_device,设备列表，用于快速进行遍历操作
     *  4、lock，线程同步锁
     *  5、filter_channel,过滤报文的通道
     *  6、getFilter_gather，过滤报文的采集器
     *
     ***********************************************************************************/
    private final HashMap<Integer, MyDevice> map_device = new HashMap<Integer,MyDevice>();
    List<String> lst_msg= new ArrayList<String>();
    private final Object lock = new Object();
    protected LinkedBlockingQueue<MyHexCode> queue_code = new LinkedBlockingQueue<MyHexCode>();
    protected LinkedBlockingQueue<MyHexCode> queue_mqtt_msg = new LinkedBlockingQueue<MyHexCode>();
    protected MyLogThread thread = null;
    protected int filter_channel = 0;
    protected int filter_gather = 0;
    protected int debug_channel = 0;
    public static MyLog sinTon = null;
    protected int     last_debug_tick = 0;
    protected boolean debug_flag = false;
    protected boolean mqtt_debug_flag = false;
    protected boolean woking_flag = true;

    public static MyLog getSinTon(){
        if(sinTon == null){
            sinTon = new MyLog();
        }
        return sinTon;
    }

    public void log(String sMsg){
        lst_msg.add(sMsg);
        System.out.println(sMsg);

        try{
            String sTimeMsg = DateTime.now().toString("yyyy/MM/dd HH:mm:ss");
            try (FileWriter fw = new FileWriter("log.txt", true)) {
                fw.write(sTimeMsg+sMsg + System.lineSeparator());
            } catch (IOException e) {
                e.printStackTrace();
            }
            
            RealtimePublisher.getSinTon().pushLog(sTimeMsg + " " + sMsg);
        }
        catch (Exception ex){

        }

    }

    public void start(){

        thread = new MyLogThread();
        thread.start();
    }


    /*
      @ 函数名称:   logCode
      @ 说明:      记录调试报文
      @ 参数:      1、code调试报文
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void logCode(int nChannelNO, int sendFlag,byte[] data){



        try{

            //输出到控制台
            if (debug_channel == nChannelNO){

                String sHexCode = CommonFun.byteArrayToHexStr(data);
                Integer nChannel = nChannelNO;
                String sChannelNO = nChannel.toString();
                String sSendFlag = sChannelNO+"rec:";
                if (sendFlag == 1){
                    sSendFlag = sChannelNO+"send:";
                }
                String sTime = DateTime.now().toString();
              //  System.out.println(sTime+sSendFlag+sHexCode+"\n");

                MyLog.getSinTon().log(sTime+sSendFlag+sHexCode+"\n");

            }

            int nGap = CommonFun.GetGap(last_debug_tick);
            if (nGap > 600){
                return;
            }

            //输出到调试软件
            if (filter_channel != 0 && nChannelNO == filter_channel && queue_code.size() < 2000){
                MyHexCode code = new MyHexCode(nChannelNO,sendFlag,data);
                queue_code.put(code);
            }


        }
        catch (Exception ex){

        }
    }

    /*
     @ 函数名称:   setDebug
     @ 说明:      设置调试通道
     @ 参数:      1、nChannelNO,通道号
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void setControlDebugChannel(int nChannelNO){

        debug_channel = nChannelNO;



    }

    /*
      @ 函数名称:   setDebug
      @ 说明:      设置调试通道
      @ 参数:      1、nChannelNO,通道号
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void setDebug(int nChannelNO){

        filter_channel = nChannelNO;
        debug_channel = nChannelNO;

        //设置debug
        debug_flag = true;
        last_debug_tick = CommonFun.GetTick();
    }

    /*
     @ 函数名称:   callTick
     @ 说明:      定时回调函数
     @ 参数:      无
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void workFun(){

        while(woking_flag){

            try{

                Thread.sleep(10);
                callTick();
            }
            catch (Exception ex ){

            }

        }


    }
    /*
      @ 函数名称:   callTick
      @ 说明:      定时回调函数
      @ 参数:      无
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void callTick(){

        try{
            if (queue_code.size() >0){
                MyHexCode code = queue_code.poll();
                if (null != code){

                    ManageStub.sinTon.sendTcpDebug(code);


                }

            }
        }
        catch (Exception ex){

        }
    }

}
