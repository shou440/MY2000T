package myeletric.gather.iec104sub;

import org.joda.time.DateTime;

public class MyIEC104ClientCallSession extends MyIECClientSession{

    private static final int  CALLALL_STATE_INIT         = 0x00;
    private static final int CALLALL_STATE_WAIT_CONFIRM  = 0x01;
    private static final int CALLALL_READDATA            = 0x02;

    public MyIEC104ClientCallSession(MyIEC104Gather gather1) {
        super(gather1);
    }


    //状态机:发送总召唤数据激活
    public void state_Init(){

        byte[] data = new byte[1];
        data[0] = 0x14;
        byte[] asdu = buildASDU(C_IC_NA_1,1,COT_ACT,0,data);

        if (null == asdu || gather == null){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        gather.SendIFrame(asdu);
        tm_lastSend = DateTime.now();
        SwitchState(CALLALL_STATE_WAIT_CONFIRM);

    }

    //状态机:等待子站激活确认
    public void state_confirm(byte[] rec){

        if (null == rec || rec.length < 10){
            return;
        }

        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = rec[rec.length-1];
        if (nFrameType == MyIECClientSession.C_IC_NA_1
                && nCot == MyIECClientSession.COT_ACTCON
                && nInfoType == 0x14){

            tm_lastSend = DateTime.now();
            SwitchState(CALLALL_READDATA);
        }
    }

    //状态机:读取数据
    public void state_read(byte[] rec){

        if (null == rec || rec.length != 16){
            return;
        }

        int nFrameType = rec[6];
        int nCot = rec[8];
        int nInfoType = rec[rec.length-1];
        if (nFrameType == MyIECClientSession.C_IC_NA_1
                && nCot == MyIECClientSession.COT_ACTTERM
                && nInfoType == 0x14){

            tm_lastSend = DateTime.now();
            SwitchState(SESSION_STATE_CMPLT);


        }
    }



    @Override
    public void callTick(byte[] rec){

        //判断是否响应超时
        if(IsResponseTimeout()){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        switch (session_state){

            case CALLALL_STATE_INIT:{
                state_Init();
                break;
            }
            case CALLALL_STATE_WAIT_CONFIRM:{
                state_confirm(rec);
                break;
            }
            case CALLALL_READDATA:{
                state_read(rec);
                break;
            }
        }

    }

}
