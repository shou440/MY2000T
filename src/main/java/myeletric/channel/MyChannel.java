package myeletric.channel;


import com.alibaba.fastjson.JSONObject;
//import com.sun.jmx.snmp.Timestamp;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyDeviceContainer;
import myeletric.gather.MyGather;
import myeletric.gather.MyGatherContainer;
import myeletric.log.MyHexCode;
import myeletric.log.MyLog;
import org.joda.time.DateTime;

import java.util.ArrayList;

//通讯通道
public class MyChannel {

    /*******************************************************************************************************************************************************
     *                 数据定义
     *
     *  1 channel_type,通道类型
     *  2、channel_no，通道号
     *  3 channel_name,通道名称
     *  3 source_ip,源IP
     *  4 source_port,源端口号
     *  5 dest_ip,目的地址
     *  6 dest_port,目的端口
     *  7 com_port,串口号
     *  8 port_baud,波特率
     *  9 com_parity,校验方式
     *  10 start_bits,起始位
     *  11 stop_bits,停止位
     *  12 com_param,通讯附加参数
     *  13 time_out，通讯超时间隔，在超时内无接收数据则认为断线
     *  14 cur_gather,当前正在执行的轮询或者操作的采集器
     *  15 gather_index,当前的采集器索引
     ***************************************************************************************************************************************/
    public String     channel_type = "TCPServer";
    public int        channel_no   = 0;
    public String     channel_name  = "";
    public String     source_ip  = "127.0.0.1";
    public int        source_port  = 2404;
    public String     dest_ip  = "127.0.0.1";
    public int        dest_port  = 2404;
    public String     com_port  = "ttys1";
    public int        port_baud  = 9600;
    public int        com_parity  = 0;
    public int        start_bits  = 1;
    public int        stop_bits   = 1;
    public String     com_param="";
    public int        time_out = 6000;
    public int        check_gap = 6000;
    public boolean    is_valid = true;

    protected ArrayList<MyGather> gather_lst = new ArrayList<MyGather>();
    protected ArrayList<MyDevice> device_lst = new ArrayList<>();


    public boolean    need_reset = false;
    public long  last_reset_tick = CommonFun.GetMsTick();
    public long  last_rec_tick = CommonFun.GetMsTick();

    public MyChannelRecThread   thread_rec = null;
    public MyChannelSendThread  thread_send = null;
    public MyChannelWorkThread  thread_work = null;
    public boolean              working = false;

 //   public Timestamp tm_start = null;
    protected MyGather cur_gather = null;
    protected int      gather_index = 0;

    protected  long last_luaTick = 0;

    /*
      @ 函数名称:   onConnected
      @ 说明:      连接回调函数
      @ 参数:      无
      @ 返回值:    命令对象
      @ 作者:      zxr
      @ 日期:      2026-3-16
   */
    public void onConnected(Object obj) {


    }

    /*
     @ 函数名称:   onConnected
     @ 说明:      断链回调函数
     @ 参数:      无
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-16
  */
    public void onDisConnected(Object obj) {


    }

    /*
    @ 函数名称:   onRec
    @ 说明:      数据接收函数
    @ 参数:      无
    @ 返回值:    true:连接成功,false:连接失败
    @ 作者:      zxr
    @ 日期:      2023-10-12
   */
    public void OnReceived(Object data) {

        //提取当前的Gather
        if (null != cur_gather){
            cur_gather.onReceived(data);
        }

        if (data instanceof byte[]) {
            MyLog.getSinTon().logCode(channel_no,0,(byte[])data);
        }

    }
    /*
   @ 函数名称:   onGatherReset
   @ 说明:      数据网关复位
   @ 参数:      obj,数据对象
   @ 返回值:    无
   @ 作者:      zxr
   @ 日期:      2026-3-16
   */
    public void onGatherReset(MyGather obj) {


    }

    /*
   @ 函数名称:   onRec
   @ 说明:      发送数据回调函数
   @ 参数:      obj,数据对象
   @ 返回值:    无
   @ 作者:      zxr
   @ 日期:      2026-3-16
   */
    public void onSent(Object obj) {

    }

    /*
   @ 函数名称:   sendData
   @ 说明:      发送数据
   @ 参数:      obj,数据对象
   @ 返回值:    无
   @ 作者:      zxr
   @ 日期:      2026-3-16
   */
    public void sendData(int nGatherNO,Object obj) {

    }

    /*
   @ 函数名称:   start
   @ 说明:      启动通道
   @ 参数:      obj,数据对象
   @ 返回值:    无
   @ 作者:      zxr
   @ 日期:      2026-3-16
   */
    public void start() {

        try{
            working = true;
            need_reset  = false;

            if (thread_rec == null) {
                thread_rec  = new MyChannelRecThread(this);
            }

            if (thread_send == null) {
                thread_send = new MyChannelSendThread(this);
            }
            if (thread_work == null) {
                thread_work = new MyChannelWorkThread(this);
            }
            //启动接收线程
            thread_rec.start();
            thread_send.start();
            thread_work.start();



           // tm_start = new Timestamp(System.currentTimeMillis());
        }
        catch (Exception ex){

        }




    }

    /*
   @ 函数名称:   stop
   @ 说明:      停止通道
   @ 参数:      obj,数据对象
   @ 返回值:    无
   @ 作者:      zxr
   @ 日期:      2026-3-16
   */
    public void stop() {



    }

    /*
  @ 函数名称:   reset
  @ 说明:      复位通道
  @ 参数:      obj,数据对象
  @ 返回值:    无
  @ 作者:      zxr
  @ 日期:      2026-3-16
  */
    public void reset() {
        need_reset = true;

    }

    /*
     @ 函数名称:   RecThreadFun
     @ 说明:      接收数据线程回调函数
     @ 参数:
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-16
     */
    public void readFunc() {

    }

    /*
     @ 函数名称:   sendFunc
     @ 说明:      发送数据线程
     @ 参数:
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-16
     */
    public void sendFunc() {

    }

    /*
     @ 函数名称:   fetchNextGather
     @ 说明:      获取下一个轮询的网关
     @ 参数:
     @ 返回值:    下一个轮询的网关
     @ 作者:      zxr
     @ 日期:      2026-4-21
     */
    public MyGather fetchNextGather() {



        if (gather_lst.size() == 0){
            return null;
        }

        if (gather_index > gather_lst.size() - 1) {
            gather_index = 0;
        }


        //检查当前是否有插入命令，如果有则先执行插入命令
        MyGather gather = null;
        for(int i = 0; i < gather_lst.size(); i++){
            gather = gather_lst.get(i);
            if (gather != null && gather.hasCmd()){
                return gather;
            }
        }

        //如果没有则取下一个
        gather = (MyGather)( gather_lst.get(gather_index));

        gather_index++;


        return gather;

    }

    /*
       @ 函数名称:   sendFunc
       @ 说明:      发送数据线程
       @ 参数:
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2026-3-16
       */
    public void checkChannel() {

    }



    /*
    @ 函数名称:   sendFunc
    @ 说明:      发送数据线程
    @ 参数:
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2026-3-16
    */
    public void workFunc() {

        int index = 0;
        while (working) {

            try
            {
                Thread.sleep(10);

                if(channel_no == 4){
                    int kk = 0;
                }

                //检查通道是否需要重新连接
                checkChannel();

                if (index > gather_lst.size() - 1) {
                    index = 0;
                }
                MyGather gather = (MyGather)gather_lst.get(index);
                if (null != gather){
                    gather.callTick();
                }

                index++;



                long gap = CommonFun.GetMsGap(last_luaTick);
                if (gap > 30 || cur_gather.IsIdel()){
                    last_luaTick = CommonFun.GetMsTick();
                }
                else{
                    continue;
                }



                //调用gather的lua脚本回调函数
                if (cur_gather != null && cur_gather.hasLoadLua() ){
                    cur_gather.luaTick();
                }

                //切换下一个gather
                if (cur_gather == null || !cur_gather.hasLoadLua() || cur_gather.IsIdel()){
                    cur_gather = fetchNextGather();
                    if (null != cur_gather){
                        cur_gather.resetGatherState();
                    }
                }
            }
            catch (Exception ex)
            {

            }
        }
    }

    /*
       @ 函数名称:   log
       @ 说明:      记录通道异常
       @ 参数:      sMsg，异常消息
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2026-3-16
   */
    public void log(String sMsg) {

        String msg = String.format("通道%(%s)异常:%s\n",channel_no,channel_name,sMsg);
        MyLog.getSinTon().log(msg);
    }

    /*
       @ 函数名称:   loadDB
       @ 说明:      从Json对象中装载数据
       @ 参数:      sMsg，异常消息
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2026-3-16
   */
    public boolean loadDB(JSONObject json){

        if (null == json){
            return false;
        }

        try{
            channel_no = json.getInteger("channel_no");
            channel_type = json.getString("channel_type");
            channel_name = json.getString("channel_name");
            source_ip = json.getString("source_ip");
            source_port = json.getInteger("source_port");
            dest_ip = json.getString("dest_ip");
            dest_port = json.getInteger("dest_port");
            com_port = json.getString("com_port");
            port_baud = json.getInteger("port_baud");
            com_parity = json.getInteger("com_parity");
            start_bits = json.getInteger("start_bits");
            stop_bits = json.getInteger("stop_bits");
            com_param = json.getString("com_param");
            time_out = json.getInteger("time_out");
            check_gap = json.getInteger("check_gap");

            if (check_gap < 60000){
                check_gap = 60000;
            }

            if (json.getInteger("is_valid") == 1){
                is_valid = true;
            }
            else{
                is_valid = false;
            }
            return true;
        }
        catch (Exception ex){

            log("读取通道数据库文件异常："+ex.getMessage());
        }

        return true;
    }

    /*
      @ 函数名称:   bindDeviceAndGather
      @ 说明:      绑定设备到通道，并提取出数据网关
      @ 参数:      sMsg，异常消息
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-16
  */
    public void bindDeviceAndGather(){


        try{
            device_lst.clear();
            gather_lst.clear();

            ArrayList lst = MyDeviceContainer.getSinTon().getItemsByChannel(channel_no);
            for (int i = 0; i < lst.size(); i++){
                MyDevice device = (MyDevice) lst.get(i);
                if  (null != device){
                    device_lst.add(device);

                    MyGather gather = MyGatherContainer.getSinTon().getItem(device.device_no);
                    if (null != gather){
                        gather_lst.add(gather);
                    }
                }

            }
        }
        catch (Exception ex){

        }

    }
}
