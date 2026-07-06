package myeletric.device;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
//import com.sun.jmx.snmp.Timestamp;
import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.device.yx.MyYX;
import myeletric.log.MyLog;
import netscape.javascript.JSObject;

public class MyDevice {

    public final static int DEVICE_TYPE_NOMAL                   = 0x00;       //采集器状态:初始化状态
    public final static int DEVICE_TYPE_GATEWAY                  = 0x01;       //采集器状态:休眠状态
    public final static int DEVICE_TYPE_TRANS                    = 0x02;      //采集器状态:发送会话
    public final static int DEVICE_TYPE_BYPASS                  = 0x03;      //采集器状态:等待下位机响应



    /*******************************************************************************************************************************************************
     *                 数据定义
     *
     *  1 channel_no,通道号
     *  2、device_no，设备号
     *  3 device_name,设备名称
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
     *  14 gather_device_no,采集器的设备ID
     *  15 protocal,数据网关规约
     *  16 lua_file,lua脚本
     ***************************************************************************************************************************************/
    public int        channel_no   = 0;
    public int        device_type = 0;
    public int        device_no  = 0;
    public String     protocal = "";
    public int        gather_no = 0;
    public int        device_addr  = 0;
    public String     device_name  = "";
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
    public int        time_out = 0;
    public int        check_gap = 60;
    public boolean    is_valid = true;
    public String     lua_file = "";
   // public Timestamp  tm_last_rec = new Timestamp(System.currentTimeMillis());

    public boolean loadDB(JSONObject json){

        if (null == json){
            return false;
        }

        try{
            channel_no = json.getInteger("channel_no");
            device_no = json.getInteger("device_no");
            device_type = json.getInteger("device_type");
            protocal = json.getString("protocal");
            gather_no = json.getInteger("gather_no");
            device_addr = json.getInteger("device_addr");
            device_name = json.getString("device_name");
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
            lua_file = json.getString("lua_file");


            return true;
        }
        catch (Exception ex){

            MyLog.getSinTon().log("读取设备数据库文件异常："+ex.getMessage());
        }

        return true;
    }

    public  MyYC getYC(int nYCNO){
        return null;
    }

    public MyYX getYX(int nYXNO){
        return null;
    }

    //设备接收定值
    public void setParam(int nParamNO,float nParam){

        MyChannel channel = MyChannelContainer.getSinTon().getItem(channel_no);

    }


}
