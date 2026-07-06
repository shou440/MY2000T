package myeletric.gather.iec104trans;

import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.channel.mqtt.MqttMsg;
import myeletric.common.utils.CommonFun;
import myeletric.device.*;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Delayed;
import java.util.concurrent.LinkedBlockingQueue;

public class MyIEC104TransGather extends MyGather {

    public static  final int TIMEOUT_T0   = 30;    //建立连接的超时
    public static  final int TIMEOUT_T1   = 30;    //发送或测试APDU的超时
    public static  final int TIMEOUT_T2   = 10;    //无数据报文时确认的超时，t2<t1
    public static  final int TIMEOUT_T3   = 120;    //长期空闲状态下发送测试帧的超时
    public static  final int IEC104_W     = 10;     //需要多少帧数


    //报文类型
    public static final int  M_SP_NA_1     =  1;    //单点信息
    public static final int  M_DP_NA_1     =  3;    //双点信息
    public static final int  M_ME_NA_1     =  9;    //归一化值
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
    public static final int  F_SR_NA_1      =  211;    //软件升级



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
    public static final int  COT_INFO_TYPE_ERR        =  44;    //传送原因错误
    public static final int  COT_INFO_COT_ERR        =  45;    //传送原因错误
    public static final int  COT_INFO_ADDR_ERR        =  47;    //信息体地址错误

    private static final int IEC104_LINKSTATE_INIT         = 0x00;               //IEC104链路状态:初始化
    private static final int IEC104_LINKSTATE_SETUP        = 0x01;               //IEC104链路状态:建立；链路状态
    private static final int IEC104_LINKSTATE_SESSION      = 0x02;               //IEC104链路状态:会话状态
    private static final int IEC104_LINKSTATE_IDEL         = 0x03;               //IEC104链路状态:会话状态
    private static final int IEC104_LINKSTATE_ABORT        = 0x05;               //IEC104链路状态:异常状态

    /***********************************************************************************************************
     *                       变量定义
     *
     * 1、station_id,子站ID
     * 2、connection,连接
     * 3、socketChannel，连接句柄
     * 4、setupSession，链路复位会话
     * 5、RN_counter，接收帧计数器
     * 6、SN_counter，发送帧计数器
     * 7 queue_level1,1级数据线程
     ***********************************************************************************************************/
    public static final int station_id = 1;

    private int iec104_link_state = IEC104_LINKSTATE_INIT;

   // private MyIEC104TransYKSession       ykhSession  = new MyIEC104TransYKSession(this);
  //  private MyIEC104TransClockSession    clockSession = new MyIEC104TransClockSession(this);
    //private MyIEC104ReadParamSession     readParamSession = new MyIEC104ReadParamSession(this);
    private MyIEC104WriteParamSession    writeParamSession =  new MyIEC104WriteParamSession(this);
    private MyIEC104TransSession         insert_session = null;
    private MyIEC104TransSession         cur_session = null;
    private LinkedBlockingQueue<byte[]> queue_level1 = new LinkedBlockingQueue<byte[]>();

    private int RN_counter = 0;
    private int SN_counter = 0;
    protected Integer  w_counter = 0;
    private boolean t1_check_flag = false;        //T1检查标志位
    private boolean t3_check_flag = false;        //T1检查标志位


    protected List<MyTransYX> lst_yx_trans = new ArrayList<>();
    protected List<MyTransYC> lst_yc_trans = new ArrayList<>();

    protected int m_nLastRecTick = 0;

    protected DateTime tm_lastRec = DateTime.now();
    protected DateTime tm_lastSend = DateTime.now();
    protected DateTime tm_lastCallAll= DateTime.now();

    protected Float    param_value_buffer = 0.0f;        //写定值缓冲参数
    protected int      level_counter = 0;
    protected boolean  has_first_callall = false;       //未总召前不能发送突发数据
    protected int      ack_counter = 0;                 //发送数据帧计数，等待超过数量后则需要等待主站确认后才能继续发送


    private byte[] rec_buffer = null;
    public int getSN(){
        return SN_counter;
    }
    public int getRN(){
        return RN_counter;
    }



    public MyIEC104TransGather(MyDevice device) {
        super(device);
    }



    //新的连接
    @Override
    public void onConnected(){



        super.onConnected();

     //   has_inited = true;

        System.out.println("IEC104链路已连接\n");
        ResetLink();
    }

    public int getStationID(){
        return station_id;
    }


    public void CloseConnection(){

        if (null == device){
            return;
        }
        MyChannel channel1 = MyChannelContainer.getSinTon().getItem(device.channel_no);
        if (null != channel1){
            channel1.onDisConnected(this);
        }
    }

    private void SwitchIEC104State(int nNextState){

        iec104_link_state = nNextState;
    }

    //根据遥信转发点获取遥信转发点
    public MyTransYX getTransYX(Integer nTransNO){

        for(int i = 0; i < lst_yx_trans.size(); i++){
            MyTransYX transYX = lst_yx_trans.get(i);
            if (null != transYX && transYX.trans_no == nTransNO){
                return transYX;
            }

        }

        return null;
    }

    //根据遥测转发点获取遥信转发点
    public MyTransYC getTransYC(Integer nTransNO){

        for(int i = 0; i < lst_yc_trans.size(); i++){
            MyTransYC transYC= lst_yc_trans.get(i);
            if (null != transYC && transYC.trans_no == nTransNO){
                return transYC;
            }

        }

        return null;
    }

    //复位链路
    public void ResetLink(){

        //复位计接收和发送的帧计数
        RN_counter = 0;
        SN_counter = 0;
        w_counter = 0;
        tm_lastSend = DateTime.now();
        tm_lastCallAll= DateTime.now();
        tm_lastRec = DateTime.now();

        t1_check_flag = false;        //T1检查标志位
        t3_check_flag = false;        //T1检查标志位

    //    ykhSession.ResetSession();
     //   clockSession.ResetSession();
     //   readParamSession.ResetSession();
    //    readParamSession.ResetSession();

        queue_level1.clear();

        iec104_link_state = IEC104_LINKSTATE_INIT;
        ack_counter = 0;

        if (null != device){
            lst_yx_trans =  MyTransYXContainer.getSinTon().getDeviceTransYXLst(device.device_no);
            lst_yc_trans = MyTransYCContainer.getSinTon().getDeviceTransYCLst(device.device_no);
        }

        MyLog.getSinTon().log(device.device_name+"复位链路!\n");


    }



    //发送U帧(不用考虑计数器)
    public void SendUFrame(Integer ctrCode){

        byte[] cmd = new byte[6];
        int index = 0;

        cmd[index++] = 0x68;
        cmd[index++] = 0x04;
        cmd[index++] = (byte)(ctrCode&0xFF);
        cmd[index++] = 0x00;
        cmd[index++] = 0x00;
        cmd[index++] = 0x00;

        sendData(cmd);

        tm_lastSend = DateTime.now();

    }

    //创建S帧(需要考虑
    public void SendSFrame(){

        byte[] cmd = new byte[6];
        int index = 0;

        Integer nRN = getRN();

        nRN <<= 1;
        nRN = nRN&0xFFFF;

        cmd[index++] = 0x68;
        cmd[index++] = 0x04;
        cmd[index++] = 0x01;
        cmd[index++] = 0x00;

        cmd[index++] = (byte)(nRN&0xFF);
        cmd[index++] = (byte)((nRN>>8)&0xFF);

        sendData(cmd);


        tm_lastSend = DateTime.now();

    }

    //加入1级数据线程
    public void addLevel1Frame(byte[] asdu){

        try{
            queue_level1.add(asdu);

        }
        catch (Exception ex){

        }


    }

    //将数据分包
    private List<byte[]> fetchFrameLst(byte[] rec){

        List<byte[]> lst = new ArrayList<>();
        if (null== rec){
            return lst;
        }

        //和原来得数据缓冲进行平凑
        byte[] buffer = null;
        int bufferIndex = 0;
        if (rec_buffer != null){

            buffer = new byte[rec.length+rec_buffer.length];
            for(int i = 0; i < rec_buffer.length; i++){
                buffer[bufferIndex++] = rec_buffer[i];
            }
        }
        else {
            buffer = new byte[rec.length];
        }
        for(int i = 0; i < rec.length; i++){
            buffer[bufferIndex++] = rec[i];
        }

        if (null == buffer || buffer.length < 6 || buffer[0] != 0x68 ){
            return null;
        }

        int nLeft = buffer.length;
        int index  =0;
        while(nLeft > 5){

            int nLen = (int)(buffer[index+1]&0xFF);
            nLen = nLen+2;
            if (nLen < 6 || nLeft < nLen || buffer[index] != 0x68){
                break;
            }

            byte[] arr = new byte[nLen];

            for(int i = 0; i < nLen; i++){
                arr[i] = buffer[index++];
            }

            lst.add(arr);

            nLeft = buffer.length-index;

        }

        //缓存剩余部分数据
        if (index < buffer.length){
            int nLen = buffer.length-index;
            rec_buffer = new byte[nLen];
            for(int i = 0; i < rec_buffer.length; i++){
                rec_buffer[i] = buffer[index++];
            }

        }else {
            rec_buffer=null;
        }

        return lst;
    }

    //创建S帧(需要考虑
    public void SendIFrame(byte[] asdu){

        if (null == asdu || asdu.length < 4){
            return;
        }



        Integer nLen = 4+asdu.length;
        byte[] cmd = new byte[nLen+2];
        int index = 0;

        Integer nRN = getRN();
        nRN <<= 1;
        nRN = nRN&0xFFFF;

        Integer nSN = getSN();
        nSN <<= 1;
        nSN = nSN&0xFFFF;

        cmd[index++] = 0x68;

        cmd[index++] = (byte)(nLen&0xFF);     //数据长度=4+asdu长度



        cmd[index++] = (byte)(nSN&0xFF);       //发送序列号
        cmd[index++] = (byte)((nSN>>8)&0xFF);


        cmd[index++] = (byte)(nRN&0xFF);      //接收序列号
        cmd[index++] = (byte)((nRN>>8)&0xFF);

        for(int i = 0; i < asdu.length; i++){
            cmd[index++] = asdu[i];
        }

        sendData(cmd);

        SN_counter++;

        w_counter++;

        tm_lastSend = DateTime.now();

    }

    //检查帧结构是否正确
    protected boolean checkRecFrame(byte[] rec){

        int nFrameType = 0;

        if (null == rec || rec.length < 6){
            return false;
        }

        int len = rec.length;
        int asduLen = (int)(rec[1]&0xFF);
        if (rec[0] != 0x68 || asduLen != len-2){
            return false;
        }

        int nHig = 0;
        int nLow = 0;

        int nHig1 = 0;
        int nLow1 = 0;

        //获取发SN
        nHig1 = (int)(rec[3]&0xFF);
        nLow1 = (int)(rec[2]&0xFF);
        int nSN = nHig1*256+nLow1;

        nHig = (int)(rec[5]&0xFF);
        nLow = (int)(rec[4]&0xFF);
        int nRN = nHig*256+nLow;


        if ((nSN&0x01)==0 && (nRN&0x01)==0){    //I帧
            nFrameType  = 0;
        }
        else if ((nSN&0x03)==3) {              //U帧
            nFrameType  = 1;
        }
        else{                                    //S帧
            nFrameType  = 2;

        }

        nRN = (nRN>>1)&0xFFFF;
        nSN = (nSN>>1)&0xFFFF;

        //I帧和S帧需要判断接收和发送的计数器是否正确
        if(nFrameType == 0){       //处理I帧

            if (nSN != this.RN_counter /*|| nRN != this.SN_counter*/){

                SwitchIEC104State(IEC104_LINKSTATE_ABORT);
                return false;
            }

            RN_counter++;                 //接收正确则RN增加1
        }
        else if (nFrameType == 2){        //处理S帧

            if (nRN != this.SN_counter){

                SwitchIEC104State(IEC104_LINKSTATE_ABORT);
                return false;
            }
        }

        return true;
    }



    //数据接收
    @Override
    public void onReceived(Object data) {

        byte[] rec = (byte[]) data;
        if (null == rec || rec.length < 6){
            return;
        }

        try{

            m_nLastRecTick = CommonFun.GetTick();
            List<byte[]> recLst = fetchFrameLst(rec);
            for(int i = 0; i < recLst.size(); i++){

                byte[]  arr = recLst.get(i);
                queue_rec.put(arr);


            }

            tm_lastRec = DateTime.now();



            w_counter = 0;
        }
        catch (Exception ex){

            System.out.println("数据帧解析异常:"+ex.getMessage()+"\n");
        }

    }


    //状态机:链路初始化
    private void state_init(){

        ResetLink();                     //复位链路

        SwitchIEC104State(IEC104_LINKSTATE_SETUP);
    }

    //状态机:会话状态
    private void state_session(byte[] rec){

        //判断是否有当前正在执行的Session
        if (null == cur_session || cur_session.IsCmplt()  || cur_session.IsAbort()){
            SwitchIEC104State(IEC104_LINKSTATE_IDEL);
            return;
        }

        //判断是否为插入命令,是则要判断优先级

        //回调函数
        cur_session.callTick(rec);

    }

    private void ProccessASDUFrame(byte[] rec){

        if(rec == null || rec.length < 15){
            return;
        }

        Integer datType = getDataType(rec);
        Integer cot = getCot(rec);
        if(cot != COT_ACT){              //激活确认则开启新的会话
            return;
        }

        cur_session = null;

        switch (datType) {
            case C_IC_NA_1: {           //数据总召唤
                has_first_callall = true;
                createCallAllConfirm(MyIEC104TransGather.COT_ACTCON);    //激活确认帧
                createCallAllYXFrame();
                createCallAllYCFrame();
                createCallAllConfirm(MyIEC104TransGather.COT_ACTTERM);    //激活终止
                break;
            }
            case C_SE_NA_1:{                                              //写定值:归一化
                create_SE_NA1_Param(rec);
                break;
            }
            case C_SE_NC_1:{                                              //写定值:浮点数
                Create_C_SE_NC_1(rec);
                break;
            }
            case C_SE_TC_1:{
                break;
            }
            case C_SC_NB_1:                                                //单点遥控、双点遥控
            case C_SC_NA_1:{
              //  ykhSession.setupSession(rec);
                //cur_session = ykhSession;
                break;
            }
            case C_CS_NA_1:{            //时钟同步
                createSyncclockFrame(rec);
                break;
            }
            case C_RS_NA_1:{            //读取定值
            //    readParamSession.setupSession(rec);
             //   cur_session = readParamSession;;
                break;
            }

            case C_WS_NA_1:{            //写定值
                writeParamSession.setupSession(rec);
                cur_session = writeParamSession;;
                break;
            }

        }

        //如果有新的会话则回复确认
        if (null != cur_session){

            SendSFrame();      //回复确认帧

            SwitchIEC104State(IEC104_LINKSTATE_SESSION);
        }

    }




    //状态机:空闲状态
    private void state_idel(byte[] rec){

        if(rec == null || rec.length < 15){
            return;
        }

        Integer datType = getDataType(rec);
        Integer cot = getCot(rec);
        if(cot != COT_ACT){              //激活确认则开启新的会话
            return;
        }

        cur_session = null;

        switch (datType) {
            case C_IC_NA_1: {           //数据总召唤
                createCallAllConfirm(MyIEC104TransGather.COT_ACTCON);    //激活确认帧
                createCallAllYXFrame();
                createCallAllYCFrame();
                createCallAllConfirm(MyIEC104TransGather.COT_ACTTERM);    //激活终止
                SendSFrame();
                break;
            }
            case C_SE_NA_1:{                                              //写定值:归一化
                create_SE_NA1_Param(rec);
                break;
            }
            case C_SE_NC_1:{                                              //写定值:浮点数
                Create_C_SE_NC_1(rec);
                break;
            }
            case C_SE_TC_1:{
                break;
            }
            case C_SC_NB_1:                                                //单点遥控、双点遥控
            case C_SC_NA_1:{
           //     ykhSession.setupSession(rec);
               // cur_session = ykhSession;
                break;
            }
            case C_CS_NA_1:{            //时钟同步
                createSyncclockFrame(rec);
                break;
            }
            case C_RS_NA_1:{            //读取定值
             //   readParamSession.setupSession(rec);
          //      cur_session = readParamSession;;
                break;
            }

            case C_WS_NA_1:{            //写定值
                writeParamSession.setupSession(rec);
                cur_session = writeParamSession;;
                break;
            }

        }

        //如果有新的会话则回复确认
        if (null != cur_session){

            SendSFrame();      //回复确认帧

            SwitchIEC104State(IEC104_LINKSTATE_SESSION);
        }

    }

    //获取帧类型
    public static Integer getFrameType(byte[] rec){

        if (null == rec || rec.length < 6){
            return -1;
        }

        if (rec.length == 6){
            return 0;
        }
        else{
            return 1;
        }
    }

    //获取I帧的类型
    public static Integer getDataType(byte[] rec){

        Integer nDataType = 0;
        if (null == rec || rec.length < 15){
            return 0;
        }
        nDataType = rec[6]&0xFF;
        return nDataType;
    }

    //获取传送原因
    public static Integer getCot(byte[] rec){

        if (null == rec || rec.length < 15){
            return 0;
        }

        Integer nCot = rec[8]&0xFF;
        return nCot;
    }

    //处理复位帧
    public boolean proccessResetLink(byte[] rec){

        if (getFrameType(rec) == 0 ){

            Integer ctrCode = rec[2]&0x0F;
            if (ctrCode == 0x07){
                SendUFrame(0x0B);
                return true;
            }
            else if (ctrCode == 0x03){
                SendUFrame(0x83);
                w_counter = 0;
                return false;
            }
            else if (ctrCode == 0x01){
                w_counter = 0;
                return  false;
            }
        }

        return false;
    }



    /*
      @ 函数名称:   checkT1
      @ 说明:      检查是否T1超时，检查连续发送完数据帧后，等待主站端确认S帧的超时
      @ 参数:
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2025-1-2
      */
    private boolean checkT1_Timeout() {

        if (w_counter > IEC104_W){      //检查是否需要等待用户确认帧

            Integer nGap = CommonFun.GetGap(tm_lastRec,DateTime.now());
            if (nGap > TIMEOUT_T1){

                System.out.println("TIMEOUT_T1超时复位链路IEC104\n");

                ResetLink();
                CloseConnection();

                return true;
            }
        }

        return false;
    }

    /*
     @ 函数名称:   checkT3
     @ 说明:      检查是否T3超时(主站发送链路测试报文)
     @ 参数:
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2025-1-2
     */
    private boolean checkT3_Timeout() {



        Integer nGap = CommonFun.GetGap(tm_lastRec,DateTime.now());

        if (nGap > TIMEOUT_T3){

            System.out.println("TIMEOUT_T3超时复位链路IEC104\n");

            ResetLink();
            CloseConnection();

            return true;
        }

        return false;
    }

    /*
      @ 函数名称:   createActConfirmFrame
      @ 说明:      创建总召唤激活确认帧
      @ 参数:
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2025-1-2
      */
    private void createCallAllConfirm(int cot){

        byte[] asdu = new byte[10];
        Integer index = 0;


        asdu[index++] = MyIEC104TransGather.C_IC_NA_1;           //数据类型:数据总召唤
        asdu[index++] = 0x01;                                    //可变结构限定词
        asdu[index++] = (byte)(cot);                             //传输原因:激活确认
        asdu[index++] = 0x00;
        asdu[index++] = (byte)MyIEC104TransGather.station_id;    //公共地址
        asdu[index++] = 0x00;

        asdu[index++] = 0x00;                                     //信息体地址
        asdu[index++] = 0x00;
        asdu[index++] = 0x00;

        asdu[index++] = 0x14;                                      //召唤限定词:0x14

        addLevel1Frame(asdu);
    }

    /*
       @ 函数名称:   createYXFrame
       @ 说明:      创建遥信帧
       @ 参数:
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2025-1-2
       */
    private void createCallAllYXFrame(){


        Integer nYXFrameCount = 50;
        Integer nHasSent = 0;
        Integer yxAddr = 0;
        Integer nYXTotal = lst_yx_trans.size();

        while(nHasSent < nYXTotal){

            yxAddr = nHasSent+1;
            if (nYXTotal-nHasSent >= 50){
                nYXFrameCount = 50;
            }
            else{
                nYXFrameCount = nYXTotal-nHasSent;
            }


            byte[] asdu = new byte[nYXFrameCount+9];
            Integer index = 0;
            asdu[index++] = MyIEC104TransGather.M_SP_NA_1;            //数据类型:单点遥信
            asdu[index++] = (byte)((nYXFrameCount|0x80)&0xFF);        //可变结构限定词:连续模式
            asdu[index++] = MyIEC104TransGather.COT_INTROGEN;         //传送原因:响应总召唤
            asdu[index++] = 0x00;                                     //传送原因高位:0x00
            asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
            asdu[index++] = 0x00;                                     //地址高位
            asdu[index++] = (byte)(yxAddr&0xFF);                      //遥信信息体地址
            asdu[index++] = (byte)((yxAddr>>8)&0xFF);
            asdu[index++] = 0x00;

            for(int i = 0; i < nYXFrameCount; i++){

                Integer nYCTransNO = yxAddr+i;
                MyTransYX yxTrans = getTransYX(nYCTransNO);
                if (null !=  yxTrans){
                    Integer yxValue = yxTrans.yx_value;
                    asdu[index++] = (byte)(yxValue&0x01);
                }
                else{
                    asdu[index++] = 0x00;
                }
            }
            addLevel1Frame(asdu);
            nHasSent += nYXFrameCount;
        }

    }

    /*
       @ 函数名称:   create_SE_NA1_Param
       @ 说明:      处理归一化写定值
       @ 参数:
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2025-1-2
       */
    private void create_SE_NA1_Param(byte[] rec) {

        if (null == rec || rec.length < 18){
            return;
        }

        byte[] asdu = new byte[12];
        byte bytCot = rec[8];
        byte nQOS = rec[17];                          //召唤限定词
        Integer nSelFlag = (nQOS >>7)&0x01;

        Integer paramNO = rec[13]&0xFF;               //信息体地址
        paramNO <<= 8;
        paramNO += rec[12]&0xFF;

        Integer nParamValue = rec[16]&0xFF;           //归一化值
        nParamValue <<= 8;
        nParamValue += rec[15]&0xFF;


        Integer index = 0;
        asdu[index++] = MyIEC104TransGather.C_SE_NA_1;            //数据类型:归一化定值
        asdu[index++] = (byte)(0x01);                             //可变结构限定词:连续模式

        if (bytCot == MyIEC104TransGather.COT_ACT){
            asdu[index++] = MyIEC104TransGather.COT_ACTCON;          //传送原因:激活确认
            if(nSelFlag == 0){
                onSetParam(paramNO,nParamValue);
            }
        }
        else {
            asdu[index++] = MyIEC104TransGather.COT_DEACTON;         //传送原因:停止激活确认
        }
        asdu[index++] = 0x00;                                     //传送原因高位:0x00
        asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
        asdu[index++] = 0x00;                                     //地址高位

        asdu[index++] = (byte)(paramNO&0xFF);                      //遥信信息体地址
        asdu[index++] = (byte)((paramNO>>8)&0xFF);
        asdu[index++] = 0x00;

        asdu[index++] = (byte)(nParamValue&0xFF);                  //遥信信息体地址
        asdu[index++] = (byte)((nParamValue>>8)&0xFF);

        asdu[index++] = (byte)(nQOS&0xFF);

        addLevel1Frame(asdu);

    }
    /*
           @ 函数名称:   Create_C_SE_NC_1
           @ 说明:      处理浮点数写定值
           @ 参数:
           @ 返回值:    无
           @ 作者:      zxr
           @ 日期:      2025-1-2
           */
    private void Create_C_SE_NC_1(byte[] rec) {

        if (null == rec || rec.length < 20){
            return;
        }

        byte[] asdu = new byte[14];
        byte bytCot = rec[8];
        byte nQOS = rec[19];                          //召唤限定词
        Integer nSelFlag = (nQOS >>7)&0x01;

        Integer paramNO = rec[13]&0xFF;               //信息体地址
        paramNO <<= 8;
        paramNO += rec[12]&0xFF;


        int byt1 = rec[15];
        int byt2 = rec[16];
        int byt3 = rec[17];
        int byt4 = rec[18];

        int nnFloatInt  = byt1+((byt2<<8)&0xFF00)+((byt3<<16)&0xFF0000)+((byt4<<24)&0xFF000000);
        float fValue = Float.intBitsToFloat(nnFloatInt);

        Integer index = 0;
        asdu[index++] = MyIEC104TransGather.C_SE_NC_1;            //数据类型:浮点数
        asdu[index++] = (byte)(0x01);                             //可变结构限定词:连续模式



        if (bytCot == MyIEC104TransGather.COT_ACT){
            asdu[index++] = MyIEC104TransGather.COT_ACTCON;          //传送原因:激活确认
            if(nSelFlag == 0){
                Integer nNO = paramNO - 0x6201;
                this.onSetParam(nNO,fValue);
            }
        }
        else {
            asdu[index++] = MyIEC104TransGather.COT_DEACTON;         //传送原因:停止激活确认
        }
        asdu[index++] = 0x00;                                     //传送原因高位:0x00
        asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
        asdu[index++] = 0x00;                                     //地址高位

        asdu[index++] = (byte)(paramNO&0xFF);                      //遥信信息体地址
        asdu[index++] = (byte)((paramNO>>8)&0xFF);
        asdu[index++] = 0x00;

        asdu[index++] = (byte)(byt1);                               //遥信信息体地址
        asdu[index++] = (byte)(byt2);
        asdu[index++] = (byte)(byt3);
        asdu[index++] = (byte)(byt4);

        asdu[index++] = (byte)(nQOS&0xFF);

        addLevel1Frame(asdu);

    }

    /*
          @ 函数名称:   Create_C_SC_NA_1
          @ 说明:      处理单点遥控命令
          @ 参数:
          @ 返回值:    无
          @ 作者:      zxr
          @ 日期:      2026-4-29
          */
    private void Create_C_SC_NA_1(byte[] rec) {

        if (null == rec || rec.length < 20){
            return;
        }

        byte[] asdu = new byte[14];
        byte bytCot = rec[8];
        byte nQOS = rec[19];                          //召唤限定词
        Integer nSelFlag = (nQOS >>7)&0x01;

        Integer paramNO = rec[13]&0xFF;               //信息体地址
        paramNO <<= 8;
        paramNO += rec[12]&0xFF;


        int byt1 = rec[15];
        int byt2 = rec[16];
        int byt3 = rec[17];
        int byt4 = rec[18];

        int nnFloatInt  = byt1+((byt2<<8)&0xFF00)+((byt3<<16)&0xFF0000)+((byt4<<24)&0xFF000000);
        float fValue = Float.intBitsToFloat(nnFloatInt);

        Integer index = 0;
        asdu[index++] = MyIEC104TransGather.C_SC_NA_1;            //数据类型:单点遥控
        asdu[index++] = (byte)(0x01);                             //可变结构限定词:连续模式

        if (bytCot == MyIEC104TransGather.COT_ACT){
            asdu[index++] = MyIEC104TransGather.COT_ACTCON;          //传送原因:激活确认
            if(nSelFlag == 0){
                Integer nNO = paramNO - 0x6201;

                this.onSetParam(nNO,fValue);

            }
        }
        else {
            asdu[index++] = MyIEC104TransGather.COT_DEACTON;         //传送原因:停止激活确认
        }
        asdu[index++] = 0x00;                                     //传送原因高位:0x00
        asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
        asdu[index++] = 0x00;                                     //地址高位

        asdu[index++] = (byte)(paramNO&0xFF);                      //遥信信息体地址
        asdu[index++] = (byte)((paramNO>>8)&0xFF);
        asdu[index++] = 0x00;

        asdu[index++] = (byte)(byt1);                               //遥信信息体地址
        asdu[index++] = (byte)(byt2);
        asdu[index++] = (byte)(byt3);
        asdu[index++] = (byte)(byt4);

        asdu[index++] = (byte)(nQOS&0xFF);

        addLevel1Frame(asdu);

    }


    /*
       @ 函数名称:   createYCFrame
       @ 说明:      创建遥测帧
       @ 参数:
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2025-1-2
       */
    private void createCallAllYCFrame(){


        Integer nYCFrameCount = 10;
        Integer nHasSent = 0;
        Integer ycAddr = 0;
        Integer nYCTotal = lst_yc_trans.size();

        int nYCIndex = 0;

        while(nHasSent < nYCTotal){

            ycAddr = nHasSent+0x4001;

            if (nYCTotal-nHasSent >= 10){
                nYCFrameCount = 10;
            }
            else{
                nYCFrameCount = nYCTotal-nHasSent;
            }


            byte[] asdu = new byte[nYCFrameCount*5+9];    //带品质描述
            Integer index = 0;
            asdu[index++] = MyIEC104TransGather.M_ME_NC_1;            //数据类型:短浮点数
            asdu[index++] = (byte)((nYCFrameCount|0x80)&0xFF);        //可变结构限定词:连续模式
            asdu[index++] = MyIEC104TransGather.COT_INTROGEN;         //传送原因:响应总召唤
            asdu[index++] = 0x00;                                     //传送原因高位:0x00
            asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
            asdu[index++] = 0x00;                                     //地址高位
            asdu[index++] = (byte)(ycAddr&0xFF);                      //遥信信息体地址
            asdu[index++] = (byte)((ycAddr>>8)&0xFF);
            asdu[index++] = 0x00;

            String sMsg = "";

            for(int i = 0; i < nYCFrameCount; i++){

                Integer nYCTransNO = nHasSent+i+1;
                MyTransYC yc = getTransYC(nYCTransNO);

                 sMsg = "";
                if (null != yc){
                    sMsg = String.format("1111转发设备%d,转发遥测点%d\n",yc.device_no,yc.yc_no);
                    System.out.println(sMsg);
                }

                float fValue = 0.0f;
                if (null !=  yc ){

                     sMsg = String.format("转发设备%d,转发遥测点%d,值%f\n",yc.device_no,yc.yc_no,yc.getYCValue());
                    System.out.println(sMsg);
                    
                    MyYC ycItem = MyYCContainer.getSinTon().getItem(yc.device_no,yc.yc_no);
                    if (null != ycItem){

                        sMsg = String.format("转发设备%d,转发遥测点%d,值%f\n",ycItem.device_no,ycItem.yc_no,ycItem.getValue());
                        System.out.println(sMsg);

                        fValue = (float)ycItem.getValue();
                    }
                }
                int intBits = Float.floatToIntBits(fValue);
                asdu[index++] = (byte)(intBits&0xFF);
                asdu[index++] = (byte)((intBits>>8)&0xFF);
                asdu[index++] = (byte)((intBits>>16)&0xFF);
                asdu[index++] = (byte)((intBits>>24)&0xFF);

                asdu[index++] = 0x00;   //带品质描述词
            }

            addLevel1Frame(asdu);

            nHasSent += nYCFrameCount;
        }

    }

    /*
       @ 函数名称:   createSyncclockFrame
       @ 说明:      时钟同步回复帧
       @ 参数:
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2025-1-2
       */
    private void createSyncclockFrame(byte[] rec){

        if (rec == null || rec.length < 22){
            return;
        }

        //提取毫秒、分、时、日、月、年

        Integer index = 14;
        Integer nSec = rec[index+1]&0xFF;
        nSec <<= 8;
        nSec += rec[index]&0xFF;
        index +=2;

        Integer nMin = rec[index++]&0xFF;
        Integer nHour = rec[index++]&0xFF;
        Integer nDay = rec[index++]&0xFF;
        Integer nMonth = rec[index++]&0xFF;
        Integer nYear = rec[index++]&0xFF;

        //除了传送原因改成确认回复，其他赋值返回
        byte[] asdu = new byte[16];
        for(int i = 0; i < 16; i++){
            asdu[i] = rec[6+i];
        }
        asdu[2] = MyIEC104TransGather.COT_ACTCON;
        addLevel1Frame(asdu);
    }

    //处理变化遥测
    public void proccessBHYC(){

        if (device == null){
            return;
        }
        List<MyTransYC> lst= new ArrayList<>();
        List<MyTransYC> lstTransYC = MyTransYCContainer.getSinTon().getDeviceTransYCLst(device.device_no);

        //获取需要上传的变化遥测
        for(int i = 0; i <lstTransYC.size(); i++){

            MyTransYC ycTrans = lstTransYC.get(i);
            if (null != ycTrans && ycTrans.need_upload){

                lst.add(ycTrans);
            }
        }

        //每次最多上传20个遥测数据
        Integer nLen = lst.size();
        if (nLen == 0 ){
            return;
        }

        if (nLen > 10){
            nLen = 10;
        }

        Integer index = 0;
        byte[] asdu = new byte[nLen*8+6];    //3个地址+5个字节带品质描述
        asdu[index++] = MyIEC104TransGather.M_ME_NC_1;            //数据类型:短浮点数
        asdu[index++] = (byte)((nLen)&0xFF);                      //可变结构限定词:连续模式
        asdu[index++] = MyIEC104TransGather.COT_SPOT;             //传送原因:突发（变化遥测)
        asdu[index++] = 0x00;                                     //传送原因高位:0x00
        asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
        asdu[index++] = 0x00;                                     //地址高位

        for(int i = 0; i < nLen; i++){

            MyTransYC transYC = lst.get(i);
            float fValue = 0.0f;
            Integer ycAddr = 0;
            if (null !=  transYC ){
                fValue = (float)transYC.yc_value;
                ycAddr =transYC.trans_no;
            }
            transYC.need_upload = false;

            ycAddr += 0x4000;

            asdu[index++] = (byte)((ycAddr)&0xFF);    //3个信息体地址
            asdu[index++] = (byte)((ycAddr>>8)&0xFF);
            asdu[index++] = 0x00;

            int intBits = Float.floatToIntBits(fValue);
            asdu[index++] = (byte)(intBits&0xFF);
            asdu[index++] = (byte)((intBits>>8)&0xFF);
            asdu[index++] = (byte)((intBits>>16)&0xFF);
            asdu[index++] = (byte)((intBits>>24)&0xFF);

            asdu[index++] = 0x00;   //带品质描述词
        }

        //添加到一级数据缓冲
        addLevel1Frame(asdu);
    }


    //处理变化遥信帧
    public void proccessBHYX(){

        if (device == null){
            return;
        }

        List<MyTransYX> lstTransYX = MyTransYXContainer.getSinTon().getDeviceTransYXLst(device.device_no);

        //获取需要上传的变化遥测
        for(int i = 0; i <lstTransYX.size(); i++){

            MyTransYX yxTrans = lstTransYX.get(i);

            //创建一帧普通遥信变位,和一帧带SOE时标的变为遥信
            if (null != yxTrans  && yxTrans.need_upload){

                yxTrans.need_upload =false;
                Integer index = 0;
                Integer yxAddr = yxTrans.trans_no;
                Integer yxValue = yxTrans.yx_value;
                byte[] asdu = new byte[10];                                //2个地址+5个字节带品质描述
                asdu[index++] = MyIEC104TransGather.M_SP_NA_1;            //数据类型:单点信息
                asdu[index++] = (byte)(1);                                //可变结构限定词:连续模式
                asdu[index++] = MyIEC104TransGather.COT_SPOT;             //传送原因:突发（变化遥测)
                asdu[index++] = 0x00;                                     //传送原因高位:0x00
                asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
                asdu[index++] = 0x00;

                asdu[index++] = (byte)((yxAddr)&0xFF);                    //信息体地址3
                asdu[index++] = (byte)((yxAddr>>8)&0xFF);
                asdu[index++] = 0x00;

                asdu[index++] = (byte)(yxValue&0x01);

                addLevel1Frame(asdu);    //添加普通遥信变位


                index = 0;
                asdu = new byte[17];   //加7个时标
                asdu[index++] = MyIEC104TransGather.M_SP_TB_1;            //数据类型:单点信息带7个点的时标
                asdu[index++] = (byte)(1);                                //可变结构限定词:连续模式
                asdu[index++] = MyIEC104TransGather.COT_SPOT;             //传送原因:突发（变化遥测)
                asdu[index++] = 0x00;                                     //传送原因高位:0x00
                asdu[index++] = (byte)MyIEC104TransGather.station_id;     //地址低位
                asdu[index++] = 0x00;
                asdu[index++] = (byte)((yxAddr)&0xFF);                    //信息体地址3
                asdu[index++] = (byte)((yxAddr>>8)&0xFF);
                asdu[index++] = 0x00;
                asdu[index++] = (byte)(yxValue&0x01);
                DateTime tm = new DateTime();
                Integer nYear = tm.getYear()-2000;
                Integer nMonth = tm.getMonthOfYear();
                Integer nDay = tm.getDayOfMonth();
                Integer nHour = tm.getHourOfDay();
                Integer nMinute = tm.getMinuteOfHour();
                Integer nSecond = tm.getSecondOfMinute();
                Integer nMillis = tm.getMillisOfSecond()+nSecond*1000;
                asdu[index++] = (byte)(nMillis&0xFF);        //毫秒
                asdu[index++] = (byte)((nMillis>>8)&0xFF);
                asdu[index++] = (byte)(nMinute&0xFF);        //分
                asdu[index++] = (byte)(nHour&0xFF);          //小时
                asdu[index++] = (byte)(nDay&0xFF);           //日
                asdu[index++] = (byte)(nMonth&0xFF);         //月
                asdu[index++] = (byte)(nYear&0xFF);          //年

                addLevel1Frame(asdu);    //添加普通遥信变位
            }
        }
    }

    //发送一级数据
    public boolean SendLevel1Frame(){

        try{
            if (queue_level1.size() <= 0){
                return false;
            }

            long lGap = DateTime.now().getMillis() -    tm_lastSend.getMillis();

            //zxr
            if (lGap > 200){

                tm_lastSend = DateTime.now();

                byte[] asdu = queue_level1.poll();
                if (null != asdu ){

                    SendIFrame(asdu);
                    return  true;
                }

            }


        }
        catch (Exception ex){

        }

        return  false;

    }


    /*
    @ 函数名称:   sessionTick
    @ 说明:      会话回调函数
    @ 参数:      1、rec接收到的链路shuju
    @ 返回值:    子站对象
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */
    @Override
    public void callTick() {

        byte[] rec = null;

        if (queue_rec.size() > 0){
            try{
                rec = queue_rec.poll();
            }
            catch (Exception ex){

            }
        }


        //定期检查通道，如果超时未有数据，则复位链接
        if(checkT1_Timeout() || checkT3_Timeout()){
            return;
        }

        //检查是否有变化遥信
        proccessBHYX();

        //上送变化遥测不要太频繁(0.5秒刷新一次)
        //zxr
        if (++level_counter > 100 ){

            level_counter = 0;
            if (has_first_callall)
            {
                //检查是否有变化遥测
                proccessBHYC();
            }


        }


        if (null != device) {
          //  device.OnLineRegiste();
        }

        if (!checkRecFrame(rec)) {
            // return;
        }

        if (proccessResetLink(rec)) {             //处理复位帧和测试帧,如果是复位链路，则需要重新等待总召

            System.out.println("IEC104子站复位链路\n");

            ResetLink();
            SwitchIEC104State(IEC104_LINKSTATE_IDEL);
            has_first_callall = false;
            return;
        }

        //处理可变帧
        ProccessASDUFrame(rec);

        switch (iec104_link_state) {
            case IEC104_LINKSTATE_IDEL: {
                //  state_idel(rec);
                break;
            }
            case IEC104_LINKSTATE_SESSION: {
                state_session(rec);
                break;
            }

            case IEC104_LINKSTATE_ABORT: {
            //    CloseConnection();                   //关闭链接，并复位链路
                System.out.println("IEC104链路异常\n");
                ResetLink();
                SwitchIEC104State(IEC104_LINKSTATE_IDEL);
                break;
            }
        }

        //发送一级数据
        SendLevel1Frame();

    }
}
