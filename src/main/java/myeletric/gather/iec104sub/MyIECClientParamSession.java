package myeletric.gather.iec104sub;

import myeletric.command.MyCommand;
import myeletric.command.MyCommandMessage;
import myeletric.command.MyParamCommand;
import myeletric.common.utils.CommonFun;
import org.joda.time.DateTime;

public class MyIECClientParamSession extends MyIECClientSession{

    protected static final int PARAM_STATE_INIT           = 0x00;    //遥控状态:初始化
    protected static final int PARAM_STATE_SEL            = 0x01;    //遥控状态:遥控选择
    protected static final int PARAM_STATE_WAIT_COMMIT    = 0x02;    //遥控状态:等待执行或者取消
    protected static final int PARAM_STATE_COMMIT         = 0x03;    //遥控状态:遥控执行
    protected static final int PARAM_STATE_CANCEL         = 0x04;    //遥控状态:遥控取消
    private   static final int PARAM_STATE_ABORT          = 0x05;    //遥控超时

    //数据类型:默认使用浮点数据
    private int data_type = C_SE_NC_1;

    //是否需要选择
    private boolean need_sel = false;

    public MyIECClientParamSession(MyIEC104Gather gather1) {
        super(gather1);

        if (null != gather1){
            data_type = gather1.param_data_type;
            need_sel = gather1.param_sel_flag;
        }

    }

    public boolean SendParamCmd(int nCot, boolean commitFlag){

        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd || paramCmd.yc == null){
            return false;
        }

        //定值点号
        Integer nParamAddr = paramCmd.yc.param_no;
        Integer nNO = 0x6200+nParamAddr;
        float fValue = paramCmd.param_value;


        byte[] data = null;
        int index = 0;
        int cot = nCot;
        if (data_type == C_SE_NC_1){      //浮点数

            data = new byte[6];


            byte[] bytFloat = CommonFun.float2Bytes(fValue);
            for(int i = 0; i < 4; i++){
                data[index++] = bytFloat[i];
            }

        }
        else if (data_type == C_SE_NA_1){   //归一化值
            data = new byte[4];
            int nValue = (int)fValue;
            data[index++] = (byte)(nValue>>8);
            data[index++] = (byte)(nValue&0xFF);
        }
        else{
            return false;
        }

        //如果不需要选择，则直接发送限定词0x00,需要选择则发送0x01
        if (need_sel){
            data[index++] = 0x00;         //召唤限定词,直接执行
            data[index++] = 0x00;         //保留字节0x00
        }
        else {
            if (commitFlag){             //需要选择:执行选择
                data[index++] = 0x01;
                data[index++] = 0x00;
            }
            else{                       //需要选择:执行(短脉冲)
                data[index++] = 0x01;
                data[index++] = (byte)0x80;
            }
        }


        //组帧
        byte[] asdu = buildASDU(data_type,1,cot,nNO,data);
        if (null == asdu || gather == null){
            SwitchState(SESSION_STATE_ABORT);
            return false;
        }

        gather.SendIFrame(asdu);
        tm_lastSend = DateTime.now();

        return true;
    }

    //状态机:初始化
    public void State_Init(){

        if (this.command == null){
            SwitchState(SESSION_STATE_ABORT);
        }

        MyIEC104Gather iec104gather = (MyIEC104Gather)this.gather;
        if (null == iec104gather){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //定值
        int datType =  iec104gather.getParamDataType();
        boolean needSel = iec104gather.param_sel_flag;

        //判断是否需要选择先
        if (needSel){

            if (SendParamCmd(COT_ACT,true)){
                SwitchState(PARAM_STATE_SEL);
            }
            else{
                SwitchState(PARAM_STATE_ABORT);
            }
        }
        else{
            if (SendParamCmd(COT_ACT,false)){   //不需要选择，直接执行
                SwitchState(PARAM_STATE_COMMIT);
            }
            else{
                SwitchState(PARAM_STATE_ABORT);
            }

        }

    }

    //状态机:等待选择确认
    public void State_SelConfirm(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        MyIEC104Gather iec104Gather =  (MyIEC104Gather)this.gather;
        if (null == iec104Gather){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //遥控代码:0合,1:分
        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd){
            return;
        }


        int nFrameType = rec[6];
        int nCot = rec[8];
        if (nFrameType == iec104Gather.param_data_type
                && nCot == MyIECClientSession.COT_ACTCON){

            tm_lastSend = DateTime.now();
            SwitchState(PARAM_STATE_WAIT_COMMIT);

            //定值选择
            MyCommandMessage msg = new MyCommandMessage(MyCommandMessage.CMD_MSG_PREPARED);
            if (null != command){
                command.onMessage(msg);
            }

        }

    }

    //状态机:等待用户执行或取消
    public void State_WaitCommit(byte[] rec){

        if(this.command == null){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //检查是否超时未
        if (paramCmd.getState() == MyCommand.STATE_COMMITING){

            SendParamCmd(COT_ACT,true);
            SwitchState(PARAM_STATE_COMMIT);

        }
        else if (paramCmd.getState() == MyCommand.STATE_CANCEL) {
            SendParamCmd(COT_DEACT,false);  //撤销激活
            SwitchState(PARAM_STATE_CANCEL);
        }


    }

    //状态机:等待遥控执行返回
    public void State_Commit(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        //遥控代码:0合,1:分
        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd){
            return;
        }


        int nFrameType = rec[6];
        int nCot = rec[8];
        if (nFrameType == data_type
                && nCot == MyIECClientSession.COT_ACTCON){

            //判断如果遥控执行成功，则发送消息给命令
            MyCommandMessage msg = new MyCommandMessage(MyCommandMessage.CMD_MSG_CMPLT);
            if (null != command){
                command.onMessage(msg);
            }

            tm_lastSend = DateTime.now();
            SwitchState(SESSION_STATE_CMPLT);
        }


    }

    //状态机:等待遥控取消
    public void State_Cancel(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        //遥控代码:0合,1:分
        MyParamCommand paramCmd  = (MyParamCommand)this.command;
        if (null == paramCmd){
            return;
        }


        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = rec[rec.length-1];
        if (nFrameType == MyIECClientSession.C_SC_NA_1
                && nCot == MyIECClientSession.COT_DEACTON){

            tm_lastSend = DateTime.now();
            SwitchState(SESSION_STATE_CMPLT);
        }


    }


    //回调函数
    @Override
    public void callTick(byte[] rec){

        //判断是否响应超时
        if(IsResponseTimeout()){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        switch (session_state){

            case PARAM_STATE_INIT:{
                State_Init();
                break;
            }
            case PARAM_STATE_SEL:{           //等待选择返回
                State_SelConfirm(rec);
                break;
            }
            case PARAM_STATE_WAIT_COMMIT:{   //等待用户执行
                State_WaitCommit(rec);
                break;
            }
            case PARAM_STATE_COMMIT:{        //遥控执行
                State_Commit(rec);
                break;
            }
            case PARAM_STATE_CANCEL:{        //遥控取消
                State_Cancel(rec);
                break;
            }
        }


    }

}
