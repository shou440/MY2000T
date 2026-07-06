package myeletric.gather.iec104sub;

import myeletric.command.MyCommand;
import myeletric.common.utils.CommonFun;
import org.joda.time.DateTime;

public class MyIECClientSession {

    //报文类型
    public static final int  M_SP_NA_1     =  1;     //单点信息
    public static final int  M_DP_NA_1     =  3;     //双点信息
    public static final int  M_ME_NA_1     =  9;     //归一化值
    public static final int  M_ME_NB_1     =  11;    //标度化值
    public static final int  M_ME_NC_1     =  13;    //短浮点值
    public static final int  M_SP_TB_1     =  30;    //带时标单点信息
    public static final int  M_DP_TB_1     =  31;    //带时标的双点信息
    public static final int  M_FT_NA_1     =  42;    //故障信息
    public static final int  M_IT_NB_1     =  206;    //累计量，短浮点
    public static final int  M_IT_TC_1     =  207;    //带时标累计量，短浮点
    public static final int  C_SC_NA_1     =  45;    //单点命令
    public static final int  C_SC_NB_1     =  46;    //双点命令
    public static final int  C_SE_NA_1     =  48;    //归一化定值设定命令
    public static final int  C_SE_NC_1     =  50;    //短浮点定值设定命令
    public static final int  C_SE_TC_1     =  61;    //短浮点定值设定命令
    public static final int  M_EI_NA_1     =  70;    //初始化命令结束
    public static final int  C_IC_NA_1     =  100;    //电站总召唤命令
    public static final int  C_CI_NA_1     =  101;    //电能召唤命令
    public static final int  C_CS_NA_1     =  103;    //时钟同步命令
    public static final int  C_TS_NA_1     =  104;    //测试命令
    public static final int  C_RP_NA_1     =  105;    //复位进程命令
    public static final int  C_SR_NA_1     =  200;    //切换定值区
    public static final int  C_RR_NA_1     =  201;    //读取定值区
    public static final int  C_RS_NA_1     =  202;    //读取定值
    public static final int  C_WS_NA_1     =  203;    //写定值
    public static final int  F_FR_NA_1     =  210;    //文件传输
    public static final int  F_SR_NA_1     =  211;    //软件升级



    //传送原因
    public static final int  COT_INVALID      =  0;    //未用
    public static final int  COT_CYC          =  1;    //周期、循环per/cyc
    public static final int  COT_BAKSCAN      =  2;    //背景扫描
    public static final int  COT_SPOT         =  3;    //突发
    public static final int  COT_INIT         =  4;    //初始化
    public static final int  COT_REQ          =  5;    //请求或者被请求req
    public static final int  COT_ACT          =  6;    //激活act
    public static final int  COT_ACTCON       =  7;    //确认激活act
    public static final int  COT_DEACT        =  8;    //停止激活deact
    public static final int  COT_DEACTON      =  9;    //停止激活deact确认
    public static final int  COT_ACTTERM      =  10;    //激活终止
    public static final int  COT_FILE         =  13;    //文件传输
    public static final int  COT_INTROGEN     =  20;    //响应站召唤introgen
    public static final int  COT_GRP1         =  21;    //响应1组召唤
    public static final int  COT_GRP2         =  22;    //响应1组召唤
    public static final int  COT_GRP3         =  23;    //响应1组召唤
    public static final int  COT_GRP4         =  24;    //响应1组召唤
    public static final int  COT_GRP5         =  25;    //响应1组召唤
    public static final int  COT_GRP6         =  26;    //响应1组召唤
    public static final int  COT_GRP7         =  27;    //响应1组召唤
    public static final int  COT_GRP8         =  28;    //响应1组召唤
    public static final int  COT_GRP9         =  29;    //响应1组召唤
    public static final int  COT_GRP10        =  30;    //响应1组召唤
    public static final int  COT_GRP11        =  31;    //响应1组召唤
    public static final int  COT_GRP12        =  32;    //响应1组召唤
    public static final int  COT_GRP13        =  33;    //响应1组召唤
    public static final int  COT_GRP14        =  34;    //响应1组召唤
    public static final int  COT_GRP15        =  35;    //响应1组召唤
    public static final int  COT_GRP16        =  36;    //响应1组召唤



    public static final int  SESSION_STATE_ABORT     = 0x50;
    public static final int  SESSION_STATE_CMPLT     = 0x51;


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
    protected Integer session_state = 0;
    protected MyIEC104Gather gather = null;
    protected DateTime tm_lastSend = DateTime.now();
    protected DateTime tm_lastRec = DateTime.now();
    protected Integer retry_times = 0;
    protected MyCommand command = null;


    public MyIECClientSession(MyIEC104Gather gather1){
        gather = gather1;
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
        this.command = null;
    }

    //设置插入命令
    public void setCommand(MyCommand command1){

        this.command = command1;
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


    //检查帧结构是否正确
    protected boolean checkRecFrame(byte[] rec){

        if (null == rec || rec.length < 6){
            return false;
        }

        Integer len = rec.length;
        if (rec[0] != 0x68 || rec[1] != len-2){
            return false;
        }

        return true;
    }

    //发送U帧(不用考虑计数器)
    public byte[] buildASDU(int datType, int byteCount, int cot,
                            int nInfoAddr,byte[] data){

        if (data == null || gather == null){
            return null;
        }

        int nLen = data.length;
        int nAddr = gather.getStationID();
        byte[] asdu = new byte[9+nLen];
        int index = 0;

        asdu[index++] = (byte)(datType&0xFF);     //数据类型(1字节)
        asdu[index++] = (byte)(byteCount&0xFF);   //字节个数(1字节)

        asdu[index++] = (byte)(cot&0xFF);          //传送原因(2字节)
        asdu[index++] = (byte)(0x00);

        asdu[index++] = (byte)(nAddr&0xFF);        //站址(2字节)
        asdu[index++] = (byte)((nAddr>>8)&0xFF);

        asdu[index++] = (byte)(nInfoAddr&0xFF);        //信息体(3字节)
        asdu[index++] = (byte)((nInfoAddr>>8)&0xFF);
        asdu[index++] = (byte)((nInfoAddr>>16)&0xFF);

        for(int i = 0; i < data.length; i++){
            asdu[index++] = data[i];
        }

        return asdu;
    }



    //回调函数
    public void callTick(byte[] rec){

    }
}
