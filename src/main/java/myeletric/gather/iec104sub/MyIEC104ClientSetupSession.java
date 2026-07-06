package myeletric.gather.iec104sub;

import org.joda.time.DateTime;

public class MyIEC104ClientSetupSession extends MyIECClientSession{

    private static final int  SETUP_STATE_INIT            = 0x00;
    private static final int  SETUP_STATE_WAIT_CONFIRM    = 0x01;
    private static final int  SETUP_STATE_CONTERM         = 0x02;

    public MyIEC104ClientSetupSession(MyIEC104Gather gather1) {
        super(gather1);
        session_state  = SETUP_STATE_INIT;

    }

    @Override
    public void ResetSession(){

        session_state = SETUP_STATE_INIT;
        tm_lastSend = DateTime.now();
        retry_times  =0;
    }

    //状态机:初始化
    private void state_Init(byte[] rec){

        gather.SendUFrame(7);
        tm_lastSend = DateTime.now();
        SwitchState(SETUP_STATE_WAIT_CONFIRM);
    }

    //状态机:初始化
    private void state_waitConfirm(byte[] rec){

        if (IsResponseTimeout()){
            SwitchState(SESSION_STATE_ABORT);
        }

        if (!checkRecFrame(rec)){
            return;
        }

        if (rec[1] == 0x04
                && rec[2] == 0x0B
                && rec[3] == 0x00
                && rec[4] == 0x00
                && rec[5] == 0x00){

            //SwitchState(SETUP_STATE_CONTERM);
            //SwitchState(SETUP_STATE_CONTERM);    //不用等待初始化结束贞
            SwitchState(SESSION_STATE_CMPLT);

        }

    }

    //状态机:初始化结束
    private void state_conTerm(byte[] rec){

        if (IsResponseTimeout()){
            SwitchState(SESSION_STATE_ABORT);
        }

        if (rec== null || rec.length != 16){
            return;
        }

        int nFrameType = rec[6];
        int nCot = (int)(rec[8]);

        if (nFrameType ==MyIECClientSession.M_EI_NA_1
                && nCot == MyIECClientSession.COT_INIT) {

            if (null != gather){
                gather.SendSFrame();
                SwitchState(SESSION_STATE_CMPLT);
            }


        }

    }

    //回调函数
    @Override
    public void callTick(byte[] rec){

        //超过重发次数，则复位链路
        switch (session_state){

            case SETUP_STATE_INIT:
            {
                state_Init(rec);
                break;
            }
            case SETUP_STATE_WAIT_CONFIRM:
            {
                state_waitConfirm(rec);
                break;
            }
            case SETUP_STATE_CONTERM:{    //等待初始化结束帧

                state_conTerm(rec);
                break;
            }

        }

    }
}
