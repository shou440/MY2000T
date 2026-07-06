package myeletric.gather.iec104trans;

import myeletric.command.MyCommand;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import org.joda.time.DateTime;

import java.util.concurrent.LinkedBlockingQueue;

public class MyIEC104TransSession {

    public static final int  SESSION_STATE_INIT            = 0x00;
    public static final int  SESSION_STATE_PREPARE         = 0x01;
    public static final int  SESSION_STATE_COMFIRM         = 0x02;
    public static final int  SESSION_STATE_COMMITTING      = 0x03;
    public static final int  SESSION_STATE_ABORT           = 0x50;
    public static final int  SESSION_STATE_CMPLT           = 0x51;


    /*******************************************************************************************************
     *                      变量定义
     *
     * 1、session_state,会话状态
     * 2、gather，采集器
     * 3、tm_lastSend,
     *
     *
     *
     *
     *
     *******************************************************************************************************/
    protected Integer session_state = SESSION_STATE_INIT;
    protected Integer session_cot   = 0;
    protected MyIEC104TransGather gather = null;
    protected DateTime tm_lastSend = DateTime.now();
    protected DateTime tm_lastRec = DateTime.now();
    protected Integer retry_times = 0;
    protected MyCommand cur_command = null;
    protected byte[]   rec_buffer = null;
    protected MyDevice gather_device = null;
    private LinkedBlockingQueue<byte[]> send_buffer = new LinkedBlockingQueue<byte[]>();



    public MyIEC104TransSession(MyIEC104TransGather gather1){
        gather = gather1;
        if (null != gather1){
            gather_device = gather1.getDevice();
        }
    }

    public void SwitchState(Integer nNextState){
        session_state = nNextState;
        retry_times = 0;
    }

    //是否重发次数超限
    public boolean IsRetryTimeout(){

        if (retry_times > 3){
            return true;
        }

        return false;
    }


    public void ResetSession(){

        tm_lastSend = DateTime.now();
        tm_lastRec = DateTime.now();
        retry_times =  0;
        session_state = 0;
        rec_buffer = null;
        this.cur_command = null;
    }

    public void setupSession(byte[] rec){

        ResetSession();
        rec_buffer = rec;


    }



    //是否已经完成，可以废弃
    public boolean IsCmplt(){

        if (session_state == SESSION_STATE_CMPLT){
            return  true;
        }
        return  false;
    }

    public boolean IsAbort(){

        if (session_state == SESSION_STATE_ABORT){
            return  true;
        }
        return  false;
    }

    //判断是否超时无响应
    public boolean IsResponseTimeout(){

        if (null == tm_lastRec){
            return true;
        }

        Integer gap = CommonFun.GetGap(DateTime.now(),tm_lastSend);
        if (gap > 10){
            return true;
        }

        return false;
    }

    //添加一级数据到系统缓冲中
    protected void addToSendBuffer(byte[] asdu){

        if (null != gather){
            try{
                // send_buffer.add(asdu);
                gather.addLevel1Frame(asdu);
            }
            catch (Exception ex){

            }

        }
    }


    //发送数据
    protected void sendData(byte[] cmd){

        if (null != gather){
            gather.SendIFrame(cmd);
        }

    }

    //获取发送数据缓冲
    protected  byte[] fetchSendBuffer(){

        try{
            byte[] cmd =      send_buffer.poll();
            return cmd;
        }
        catch (Exception ex){

        }
        return null;
    }

    //状态机:初始化
    private void state_Init(){





    }

    //回调函数
    public void callTick(byte[] rec){

        switch (session_state){
            case SESSION_STATE_INIT:
            {
                state_Init();
                break;
            }
        }

    }
}
