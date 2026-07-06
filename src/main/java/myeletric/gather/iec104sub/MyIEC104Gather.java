package myeletric.gather.iec104sub;

import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.command.MyCommand;
import myeletric.command.MyParamCommand;
import myeletric.common.utils.CommonFun;
import myeletric.debug.CodePakageContainer;
import myeletric.device.MyDevice;
import myeletric.device.MyYC;
import myeletric.device.MyYCContainer;
import myeletric.device.yx.MyYX;
import myeletric.device.yx.MyYXContainer;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


//IEC104数据采集规约
public class MyIEC104Gather extends MyGather {


    private static final int IEC104_LINKSTATE_INIT        = 0x00;               //IEC104链路状态:初始化
    private static final int IEC104_LINKSTATE_SETUP       = 0x01;               //IEC104链路状态:建立；链路状态
    private static final int IEC104_LINKSTATE_SESSION     = 0x02;               //IEC104链路状态:会话状态
    private static final int IEC104_LINKSTATE_CLOCK       = 0x03;               //IEC104链路状态:会话状态
    private static final int IEC104_LINKSTATE_INSERT      = 0x04;               //IEC104链路状态:插入命令
    private static final int IEC104_LINKSTATE_IDEL        = 0x05;               //IEC104链路状态:空闲状态
    private static final int IEC104_LINKSTATE_ABORT       = 0x06;               //IEC104链路状态:异常状态

    private static final int MAX_BUF_LEN                  = 10000;               //IEC104链路状态:初始化

    /***********************************************************************************************************
     *                       变量定义
     *
     * 1、station_id,子站ID
     * 2、connection,连接
     * 3、socketChannel，连接句柄
     * 4、setupSession，链路复位会话
     * 5、RN_counter，接收帧计数器
     * 6、SN_counter，发送帧计数器
     ***********************************************************************************************************/
    public int station_id = 1;
    private int link_state = IEC104_LINKSTATE_INIT;
    private MyIEC104ClientSetupSession setupSession = null;
    private MyIEC104ClientCallSession  callSession = null;
    private MyIEC104ClientYKSession ykhSession  = null;
    private MyIECClientParamSession paramSession  = null;
    private MyIECClientSession cur_session = null;
    private MyIECClientSession insert_session = null;
    private int RN_counter = 0;
    private int SN_counter = 0;
    private int ack_counter = 0;
    protected DateTime tm_lastSend = DateTime.now();
    protected DateTime tm_lastCallAll= DateTime.now();
    protected DateTime tm_lastTest= DateTime.now();
    private boolean    has_link_setup = false;
    private int       last_link_state = IEC104_LINKSTATE_SESSION;
    protected boolean param_sel_flag = false;                         //定值设定是否需要选择
    protected int     param_data_type = MyIECClientSession.C_SE_NC_1;    //浮点数
    private byte[]    rec_buffer = new byte[MAX_BUF_LEN];
    private int       buffer_index = 0;
    private boolean   need_sel = false;
    private boolean   need_setParam = false;
    private int       param_no = 0;
    private float       param_value = 0;
    private int       last_rec_tick = CommonFun.GetTick();



    public MyIEC104Gather(MyDevice deviceInfo) {
        super(deviceInfo);

        try{
            station_id = Integer.parseInt(deviceInfo.com_param);
        }
        catch (Exception ex){

        }

    }

    public int getSN(){
        return SN_counter;
    }

    public int getRN(){
        return RN_counter;
    }



    //定值数据类型
    public int getParamDataType(){
        return param_data_type;
    }

    //定值设定是否需要选择
    public boolean getParamSelFlag(){
        return param_sel_flag;
    }


    //新的连接
    @Override
    public void onConnected( ){

        super.onConnected();
        ResetLink();
    }

    public int getStationID(){
        return station_id;
    }



    private void SwitchState(int nNextState){

        link_state = nNextState;
    }


    //复位链路
    public void ResetLink(){



        //复位计接收和发送的帧计数
        RN_counter = 0;
        SN_counter = 0;
        ack_counter = 0;
        tm_lastSend = DateTime.now();
        tm_lastCallAll= DateTime.now();


        if (null != setupSession){
            setupSession.ResetSession();
        }

        if (null != callSession){
            callSession.ResetSession();
        }

        if (null != ykhSession){
            ykhSession.ResetSession();
        }

        if (null != paramSession){
            paramSession.ResetSession();
        }

        link_state = IEC104_LINKSTATE_INIT;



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

        ack_counter = 0;

        tm_lastSend = DateTime.now();

    }

    //将数据分包
    private List<byte[]> fetchFrameLst(byte[] rec){

        List<byte[]> lst = new ArrayList<>();
        if (null== rec){
            return lst;
        }

        if (buffer_index+rec.length >= MAX_BUF_LEN ){
            resetGatherState();
        }

        //将数据拷贝到缓冲后面
        System.arraycopy(rec, 0, rec_buffer, buffer_index, rec.length);
        buffer_index = buffer_index+rec.length;



        //提取数据
        if (buffer_index < 6 ){

            return null;
        }

        int nLeft = buffer_index;
        int index  =0;
        while(nLeft > 5){


            if(rec_buffer[index] != 0x68){
                index++;
                nLeft = rec_buffer.length-index;




                continue;
            }

            int nLen = (int)(rec_buffer[index+1]&0xFF);
            if (nLen > buffer_index-2){
                break;
            }

            //提取数据帧
            byte[] frame = new byte[nLen+2];
            System.arraycopy(rec_buffer, index, frame, 0, nLen+2);
            index = index+nLen+2;

            nLeft = buffer_index-index;
            lst.add(frame);

          //  System.out.println("提取数据帧:"+CommonFun.byteArrayToHexStr(frame)+"\n");


        }

        buffer_index = buffer_index-index;
        if (buffer_index < 0 ){
            buffer_index = 0;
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

        tm_lastSend = DateTime.now();

    }

    //发送U帧(不用考虑计数器)
    public byte[] buildASDU(int datType, int byteCount, int cot,
                            int nInfoAddr,byte[] data){



        int nLen = data.length;
        int nAddr = station_id;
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

    //发送定值
    public boolean SendParamCmd(int nParamAddr, float fValue,int data_type){


        Integer nNO = 0x6200+nParamAddr+1;
        byte[] data = null;
        int index = 0;
        if (data_type == MyIECClientSession.C_SE_NC_1){      //浮点数

            data = new byte[5];
            byte[] bytFloat = CommonFun.float2Bytes(fValue);

            for(int i = 0; i < 4; i++){
                data[index++] = bytFloat[i];
            }
            data[index++] = 0x00;
        }
        else if (data_type == MyIECClientSession.C_SE_NA_1){   //归一化值
            data = new byte[3];
            int nValue = (int)fValue;

            data[index++] = (byte)(nValue>>8);
            data[index++] = (byte)(nValue&0xFF);
            data[index++] = 0x00;
        }
        else{
            return false;
        }

        //如果不需要选择，则直接发送限定词0x00,需要选择则发送0x01
     /*   if (!need_sel){
            data[index++] = 0x00;         //召唤限定词,直接执行
            data[index++] = 0x00;         //保留字节0x00
        }
        else {
            if (true){             //需要选择:执行选择
                data[index++] = 0x01;
                data[index++] = 0x00;
            }
            else{                       //需要选择:执行(短脉冲)
                data[index++] = 0x01;
                data[index++] = (byte)0x80;
            }
        }*/


        //组帧
        byte[] asdu = buildASDU(data_type,1,0x06,nNO,data);
        SendIFrame(asdu);
        tm_lastSend = DateTime.now();

        return true;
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

        //获取发SN
        int nSN = (int)rec[3]&0xFF;
        nSN = nSN<<8;
        nSN = nSN +(int)(rec[2]&0xFF);
        int nRN = (int)(rec[5]&0xFF);
        nRN = nRN<<8;
        nRN = nRN+(int)(rec[4]&0xFF);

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
            if (nSN != this.RN_counter || nRN != this.SN_counter){

                SwitchState(IEC104_LINKSTATE_ABORT);
                String sMsg = device.device_name+","+ String.format("可变帧计数器错误,接收:%d,%d，  发送:%d,%d\n",nSN,RN_counter,nRN,SN_counter);
                MyLog.getSinTon().log(sMsg);

                 return false;
            }

            RN_counter++;                 //接收正确则RN增加1
            if (ack_counter++ > 10){        //每3帧回复一个确认应答
                SendSFrame();


            }
        }
        else if (nFrameType == 2){
            if (nRN != this.SN_counter){

                String sMsg = device.device_name+","+String.format("固定帧计数器错误,接收:%d,%d，  发送:%d,%d",nSN,RN_counter,nRN,SN_counter);
                SwitchState(IEC104_LINKSTATE_ABORT);
                MyLog.getSinTon().log(sMsg);

                return false;
            }
        }

        return true;
    }

    //处理单点遥信
    public void proccessSPYX(byte[] rec){

        if (rec == null || rec.length < 16){
            return;
        }

        int index = 7;

        //获取遥信个数
        int nSQ = (rec[7]>>7)&0x01;
        int nYXCount = (int)(rec[index++]&0x7F);
        if((nYXCount != rec.length-15 && nSQ == 1) ||(nYXCount != (rec.length-12)/4 && nSQ == 0))
        {
            return;
        }

        //2个公共地址
        index +=2;

        //传送原因
        index +=2;

        if (null == device){
            return;
        }

        //信息体地址
        if (nSQ == 1){                          //连续编址
            int nByte1 = (int)rec[index++];
            int nByte2 = (int)rec[index++];
            int nByte3 = (int)rec[index++];
            int nYXAddr  = (nByte1&0xFF)+((nByte2<<8)&0xFF00)+((nByte3<<16)&0xFFFF00);
            for(int i = 0; i < nYXCount; i++){

                Integer nYXValue =   rec[index++]&0x01;
                MyYX yx= MyYXContainer.getSinTon().getItem(device.device_no,nYXAddr+i);
                if (null != yx) {
                    yx.setValue(nYXValue);
                }
            }
        }
        else{
            for(int i = 0; i < nYXCount; i++){

                int nByte1 = rec[index++];
                int nByte2 = rec[index++];
                int nByte3 = rec[index++];
                int nYXAddr  = (nByte1&0xFF)+((nByte2<<8)&0xFF00)+((nByte3<<16)&0xFFFF00);
                Integer nYXValue =   rec[index++]&0x01;
                MyYX yx= MyYXContainer.getSinTon().getItem(device.device_no,nYXAddr+i);
                if (null != yx) {
                    yx.setValue(nYXValue);
                }
            }
        }

    }

    //处理浮点数
    public void proccessYC_M_ME_NC_1(byte[] rec){


        if (rec == null || rec.length < 16){
            return;
        }

        int index = 7;



        //获取遥信个数
        int nSQ = (rec[7]>>7)&0x01;
        int nYCCount = (int)((rec[index++]&0x3F));
        if((nYCCount != (rec.length-15)/5 && nSQ == 1) ||(nYCCount != (rec.length-12)/8 && nSQ == 0))
        {
            return;
        }



        //2个公共地址
        index +=2;

        //传送原因
        index +=2;

        if (null == device){
            return;
        }


        //信息体地址
        if (nSQ == 1){                          //连续编址


            int nByte1 = rec[index++];
            int nByte2 = rec[index++];
            int nByte3 = rec[index++];
            int nYCAddr  = (nByte1&0xFF)+((nByte2<<8)&0xFF00)+((nByte3<<16)&0xFFFF00);
            if (nYCAddr < 0x4000){
                //return;
            }
            else{
                nYCAddr = nYCAddr - 0x4000;
            }

            for(int i = 0; i < nYCCount; i++){

                int byt1 = rec[index++];
                int byt2 = rec[index++];
                int byt3 = rec[index++];
                int byt4 = rec[index++];
                int nQuarity = rec[index++];

                int nnFloatInt  = byt1+((byt2<<8)&0xFF00)+((byt3<<16)&0xFF0000)+((byt4<<24)&0xFF000000);
                float fValue = Float.intBitsToFloat(nnFloatInt);


                MyYC yc= MyYCContainer.getSinTon().getItem(device.device_no,nYCAddr+i);
                if (null != yc) {
                    yc.setValue(fValue);

                    String sMsg = String.format("%d遥测点:%s,%f\n",nYCAddr+i,yc.yc_name,fValue);
                    System.out.println(sMsg);
                }
            }
        }
        else{



            for(int i = 0; i < nYCCount; i++){

                int nByte1 = rec[index++];
                int nByte2 = rec[index++];
                int nByte3 = rec[index++];
                int nYCAddr  = (nByte1&0xFF)+((nByte2<<8)&0xFF00)+((nByte3<<16)&0xFFFF00);

                if (nYCAddr < 0x4000){
                    //   continue;
                }
                else{
                    nYCAddr = nYCAddr - 0x4000;
                }

                int byt1 = rec[index++];
                int byt2 = rec[index++];
                int byt3 = rec[index++];
                int byt4 = rec[index++];
                int nQuarity = rec[index++];

                int nnFloatInt  = byt1+((byt2<<8)&0xFF00)+((byt3<<16)&0xFF0000)+((byt4<<24)&0xFF000000);
                float fValue = Float.intBitsToFloat(nnFloatInt);

                //MyYC property =  device.getYC(nYCAddr);

                MyYC yc= MyYCContainer.getSinTon().getItem(device.device_no,nYCAddr);
                if (null != yc) {

                    String sMsg = String.format("%d遥测点1111:%s,%f\n",nYCAddr,yc.yc_name,fValue);
                    yc.setValue(fValue);
                }
            }
        }

    }

    //处理短浮点
    public void processC_SE_NC_1(byte[] rec){

        if (null == rec || rec.length != 20){
            return;
        }

        int index = 6;
        if (rec[6] != MyIECClientSession.C_SE_NC_1  || rec[8] != 0x06){
            return;
        }

        int nAddr = rec[13];
        nAddr <<= 8;
        nAddr += rec[12];



    }

    //数据接收
    @Override
    public void onReceived(Object data) {

        byte[] rec = (byte[]) data;
        if (null == rec || rec.length < 6){
            return;
        }

        try{


            last_rec_tick = CommonFun.GetTick();
            List<byte[]> recLst = fetchFrameLst(rec);
            if (null == recLst){
                return;
            }
            for(int i = 0; i < recLst.size(); i++){

                byte[]  arr = recLst.get(i);
                queue_rec.put(arr);
            }
        }
        catch (Exception ex){

            String sErr = "数据帧解析异常:"+ex.getMessage()+"\n";
            MyLog.getSinTon().log(sErr);
        }

    }

 /*
    @ 函数名称:   onSetParam
    @ 说明:      定值参数回调函数
    @ 参数:      无
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */
    @Override
    public void onSetParam(int nParamNO,float fValue) {

        String sMsg = String.format("从机执行定值%d:%f\n",nParamNO,fValue);

        param_no = nParamNO;
        param_value = fValue;
        need_setParam = true;
        System.out.println(sMsg);
        //(nParamNO,fValue,MyIECClientSession.C_SE_NC_1);

    }
    //根据插入命令，切换到插入会话
    public boolean proccessCommand(MyCommand command){

        if (null == command ){
            return false;
        }

        if ( command.isCancel() || command.isExpired() || command.IsNeedDispose())
        {
            return false;
        }

        last_link_state = link_state;


        if (command.getCommandType() == MyCommand.COMMAND_YK){

            ykhSession.ResetSession();
            ykhSession.setCommand(command);
            insert_session = ykhSession;
            return true;
        } else if (command.getCommandType() == MyCommand.COMMAND_PARAM) {
            paramSession.ResetSession();
            paramSession.setCommand(command);
            insert_session = paramSession;
            return true;
        }


        return false;
    }

    //状态机:创建采集器
    private void state_init(){

        if (!m_bConnected ){      //如果子站还未连接，则忽略
            return;
        }

        setupSession = new MyIEC104ClientSetupSession(this);
        callSession = new MyIEC104ClientCallSession(this);
        ykhSession = new MyIEC104ClientYKSession(this);
        paramSession = new MyIECClientParamSession(this);
        has_link_setup = false;

        //   ResetLink();                     //复位链路

        SwitchState(IEC104_LINKSTATE_SETUP);
    }

    //状态机:创建采集器
    private void state_setup(byte[] rec){

        if(null == setupSession){
            return;
        }

        if (setupSession.IsCmplt()){

            cur_session = callSession;
            has_link_setup = true;

            SwitchState(IEC104_LINKSTATE_SESSION);
        }

        setupSession.callTick(rec);
    }

    //状态机:数据总召唤
    private void state_callall(byte[] rec){

        //判断是否有当前正在执行的Session
        if (null == callSession){
            SwitchState(IEC104_LINKSTATE_IDEL);
        }

        //当前命令是否执行完毕
        if (callSession.IsCmplt() || callSession.IsAbort()){

            tm_lastCallAll = DateTime.now();
            SwitchState(IEC104_LINKSTATE_IDEL);
            return;
        }

        //回调函数
        callSession.callTick(rec);
    }



    //状态机:插入命令
    private void state_insert(byte[] rec){

        //当前命令是否执行完毕
        if (null == insert_session || insert_session.IsCmplt() || insert_session.IsAbort()){
            cur_command = null;
            SwitchState(last_link_state);    //恢复会话
        }

        //回调函数
        insert_session.callTick(rec);
    }

    //状态机:空闲状态
    private void state_idel(byte[] rec){


        //定时发送测试命令
        int nGap = CommonFun.GetGap(DateTime.now(),tm_lastCallAll);
        if (nGap > 30){
            tm_lastCallAll = DateTime.now();
            callSession.ResetSession();
            SwitchState(IEC104_LINKSTATE_SESSION);
            return;
        }

        nGap = CommonFun.GetGap(DateTime.now(),tm_lastTest);
        if (nGap > 10){
            SendUFrame(0x43);
            tm_lastTest = DateTime.now();
        }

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

        int nGap = CommonFun.GetGap(last_rec_tick);
        if (nGap > 30){
            last_rec_tick = CommonFun.GetTick();
            if (channel != null){
                channel.onGatherReset(this);
            }
            return;

        }


        byte[] rec = null;
        try{
            if (queue_rec.size() > 0){
                rec = queue_rec.poll();
            }

        }
        catch (Exception ex){

        }

        //校验接收到的数据和
        if(null != rec){

            //接收到数据则将所有的子设备设置上线
            if (checkRecFrame(rec)) {

                if (rec.length == 6){
                    int nRet = rec[2];
                    if (nRet == 0x43){
                        SendUFrame(0x83);
                    }
                }
                else if (rec.length >= 16){

                    int nFrameType = rec[6];
                    int nCot = (int)(rec[8]);
                    switch (nFrameType){
                        case MyIECClientSession.M_SP_NA_1:     //单点遥信
                        {
                            proccessSPYX(rec);
                            break;
                        }
                        case MyIECClientSession.M_DP_NA_1:     //双点信息
                        {
                            break;
                        }
                        case MyIECClientSession.M_SP_TB_1:     //带时标单点遥信
                        {

                            break;
                        }
                        case MyIECClientSession.M_ME_NA_1:     //归一化值
                        {

                        }
                        case MyIECClientSession.M_ME_NC_1:     //短浮点
                        {
                            proccessYC_M_ME_NC_1(rec);
                            break;
                        }
                        case MyIECClientSession.C_SE_NC_1:{     //设置短浮点
                       //     processC_SE_NC_1(rec);
                            break;
                        }
                        case MyIECClientSession.C_SC_NA_1:    //单点遥控
                        {
                            break;
                        }
                        case MyIECClientSession.C_IC_NA_1:   //总召唤结束帧
                        case MyIECClientSession.M_EI_NA_1:   //初始化结束帧
                        {
                            if (nCot == MyIECClientSession.COT_ACTTERM){
                                SendSFrame();
                                tm_lastTest = DateTime.now();

                            }

                            break;
                        }

                    }

                }


            }
            else{
                String sErr = device.device_name+"帧校验错误\n";
                MyLog.getSinTon().log(sErr);

                if (getDevice() != null)
                {
                    MyChannel channel = MyChannelContainer.getSinTon().getItem(getDevice().channel_no);
                    if (null != channel){

                        sErr = device.device_name+"帧校验错误111\n";
                        MyLog.getSinTon().log(sErr);
                        channel.onGatherReset(this);
                    }
                    ResetLink();
                    return;
                }

            }
        }

        if(cur_command != null && (cur_command.IsNeedDispose() || cur_command.isExpired() || cur_command.isCancel())){
            cur_command = null;
            return;
        }

        //如果链路已经建立连接，有插入命令则优先处理
        if (has_link_setup && link_state != IEC104_LINKSTATE_INSERT){

            MyCommand cmd = fetchNewCommand();
            if (proccessCommand(cmd)){
                cur_command = cmd;
                SwitchState(IEC104_LINKSTATE_INSERT);
                return;
            }
        }

        //设置定值
        if(need_setParam){

            need_setParam = false;
            SendParamCmd(param_no,param_value,MyIECClientSession.C_SE_NC_1);

            System.out.println("设置定值6666666\n");
        }


        switch (link_state){

            case IEC104_LINKSTATE_INIT:{
                state_init();
                break;
            }
            case IEC104_LINKSTATE_SETUP:{
                state_setup(rec);
                break;
            }
            case IEC104_LINKSTATE_SESSION:{
                state_callall(rec);
                break;
            }
            case IEC104_LINKSTATE_CLOCK:{
                state_callall(rec);
                break;
            }
            case IEC104_LINKSTATE_INSERT:{
                state_insert(rec);
                break;
            }
            case IEC104_LINKSTATE_IDEL:{
                state_idel (rec);
                break;
            }
            case IEC104_LINKSTATE_ABORT:{

                break;
            }
        }

    }

}
