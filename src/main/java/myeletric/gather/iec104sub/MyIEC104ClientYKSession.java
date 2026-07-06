package myeletric.gather.iec104sub;

import myeletric.command.MyCommand;
import myeletric.command.MyCommandMessage;
import myeletric.command.MyYKCommand;
import myeletric.device.MyYK;
import org.joda.time.DateTime;

public class MyIEC104ClientYKSession extends MyIECClientSession{

    protected static final int YK_STATE_INIT           = 0x00;    //遥控状态:初始化
    protected static final int YK_STATE_SEL            = 0x01;    //遥控状态:遥控选择
    protected static final int YK_STATE_WAIT_COMMIT    = 0x02;    //遥控状态:等待执行或者取消
    protected static final int YK_STATE_COMMIT         = 0x03;    //遥控状态:遥控执行
    protected static final int YK_STATE_CANCEL         = 0x04;    //遥控状态:遥控取消

    private static final int YK_STATE_ABORT            = 0x05;    //遥控超时


    public MyIEC104ClientYKSession(MyIEC104Gather gather1) {
        super(gather1);
    }


    //发送遥控选择
    public void SendYKSelCmd(){

        if(this.command == null){
            return;
        }

        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            return;
        }

        //遥控代码:0合,1:分
        Integer code = 0;
        if (ykCmd.yk_code == 0){
            code = 0x81;        //合闸选择
        }
        else{
            code = 0x80;           //分闸选择
        }

        Integer ykNO = 0x6001+ykCmd.yk_item.getYk_no();

        byte[] data = new byte[1];
        data[0] = (byte)(code&0xFF);
        byte[] asdu = buildASDU(C_SC_NA_1,1,COT_ACT,ykNO,data);

        if (null == asdu || gather == null){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        gather.SendIFrame(asdu);
        tm_lastSend = DateTime.now();

    }

    //发送遥控执行
    public void SendYKCommit(Integer cot){

        if(this.command == null){
            return;
        }

        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            return;
        }

        //遥控代码:0合,1:分
        Integer code = 0;
        if (ykCmd.yk_code == 0){
            code = 0x01;        //合闸执行
        }
        else{
            code = 0x00;           //合闸执行
        }
        Integer ykNO = 0x6001+ykCmd.yk_item.getYk_no();

        byte[] data = new byte[1];
        data[0] = (byte)(code&0xFF);
        byte[] asdu = buildASDU(C_SC_NA_1,1,cot,ykNO,data);

        if (null == asdu || gather == null){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        gather.SendIFrame(asdu);
        tm_lastSend = DateTime.now();

    }



    //状态机:初始化
    public void State_Init(){

        SendYKSelCmd();

        SwitchState(YK_STATE_SEL);

    }

    //状态机:等待选择确认
    public void State_SelConfirm(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        //遥控代码:0合,1:分
        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            return;
        }
        Integer code = 0;
        if (ykCmd.yk_code == 0){
            code = 0x81;        //合闸执行
        }
        else{
            code = 0x80;           //合闸执行
        }

        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = (rec[rec.length-1]&0xFF);
        if (nFrameType == MyIECClientSession.C_SC_NA_1
                && nCot == MyIECClientSession.COT_ACTCON
                && nInfoType == code){

            tm_lastSend = DateTime.now();
            SwitchState(YK_STATE_WAIT_COMMIT);

            //发送遥控选择消息给命令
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

        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //检查是否超时未

        if (ykCmd.getState() == MyCommand.STATE_COMMITING){

            SendYKCommit(COT_ACT);    //激活
            SwitchState(YK_STATE_COMMIT);

        }
        else if (ykCmd.getState() == MyCommand.STATE_CANCEL) {
            SendYKCommit(COT_DEACT);  //撤销激活
            SwitchState(YK_STATE_CANCEL);
        }


    }

    //状态机:等待遥控执行返回
    public void State_Commit(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        //遥控代码:0合,1:分
        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            return;
        }
        Integer code = 0;
        if (ykCmd.yk_code == 0){
            code = 0x01;        //合闸执行
        }
        else{
            code = 0x00;           //合闸执行
        }

        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = (rec[rec.length-1]&0xFF);
        if (nFrameType == MyIECClientSession.C_SC_NA_1
                && nCot == MyIECClientSession.COT_ACTCON
                && nInfoType == code){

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
        MyYKCommand ykCmd  = (MyYKCommand)this.command;
        if (null == ykCmd){
            return;
        }
        Integer code = 0;
        if (ykCmd.yk_code == 0){
            code = 0x01;        //合闸执行
        }
        else{
            code = 0x00;           //合闸执行
        }

        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = rec[rec.length-1];
        if (nFrameType == MyIECClientSession.C_SC_NA_1
                && nCot == MyIECClientSession.COT_DEACTON
                && nInfoType == code){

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

            case YK_STATE_INIT:{
                State_Init();
                break;
            }
            case YK_STATE_SEL:{           //等待选择返回
                State_SelConfirm(rec);
                break;
            }
            case YK_STATE_WAIT_COMMIT:{   //等待用户执行
                State_WaitCommit(rec);
                break;
            }
            case YK_STATE_COMMIT:{        //遥控执行
                State_Commit(rec);
                break;
            }
            case YK_STATE_CANCEL:{        //遥控取消
                State_Cancel(rec);
                break;
            }
        }


    }
}
