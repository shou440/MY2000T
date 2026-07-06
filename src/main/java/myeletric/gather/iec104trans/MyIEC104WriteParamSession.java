package myeletric.gather.iec104trans;

import myeletric.command.MyCommand;

public class MyIEC104WriteParamSession extends MyIEC104TransSession{

    private Float         param_value = 0.0f;             //定值，浮点数
    private Integer       param_data_type = 0;            //定值数据类型:0,归一化,1浮点数
    //private MyParamTrans  param_trans = null;
    private int param_no = 0;



    public MyIEC104WriteParamSession(MyIEC104TransGather gather1) {
        super(gather1);
    }


    @Override
    public void ResetSession(){

        super.ResetSession();
        param_value = 0.0f;      //遥控标志位,0合闸,1跳闸
        param_data_type = 0;      //遥控标志位,0合闸,1跳闸
        //param_trans = null;
      //  param_vo = null;

    }

    //发送确认帧
    private void ackYKCmd(Integer nDatType, Integer cot, Integer nYKNO,Integer selFlag, Integer ykCode){

        byte[] asdu = new byte[10];
        Integer index = 0;
        Integer nStationID = gather.getStationID();
        Integer nYkByte = ((selFlag<<7)&0x80)+(ykCode&0x01);

        asdu[index++] = (byte)(nDatType&0xFF);     //数据类型

        asdu[index++] = (byte)(0x01);                  //可变结构限定词,1

        asdu[index++] = (byte)(cot&0xFF);                   //传送原因高位
        asdu[index++] = (byte)(0x00);                  //传送原因低位

        asdu[index++] = (byte)(nStationID&0xFF);       //公共地址低位
        asdu[index++] = (byte)((nStationID>>8)&0xFF);  //公共地址高位

        asdu[index++] = (byte)(nYKNO&0xFF);
        asdu[index++] = (byte)((nYKNO>>8)&0xFF);
        asdu[index++] = (byte)(0x00);                  //信息体地址最高位

        asdu[index++] = (byte)(nYkByte&0xFF);

        if (null != gather){
            gather.addLevel1Frame(asdu);
        }

    }

    //状态机:初始化
    private void state_init(){

        if (null == gather || rec_buffer == null || rec_buffer.length < 16){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        Integer index = 0;

        //提取数据类型
        param_data_type = rec_buffer[6]&0xFF;
        if ( MyIEC104TransGather.C_SE_NC_1 == param_data_type)
        {
            //归一化定值设定命令
        }
        else if (MyIEC104TransGather.C_SE_TC_1 == param_data_type){

        }

        //提取传送原因
        byte bytCot = rec_buffer[8];

        //提取遥控地址
        index = 12;
        Integer ykAddr = (Integer) (rec_buffer[index+2]&0xFF);
        ykAddr <<= 8;
        ykAddr += (Integer) (rec_buffer[index+1]&0xFF);
        ykAddr <<= 8;
        ykAddr += (Integer) (rec_buffer[index]&0xFF);
        index += 3;

        //遥控操作类型:选择还是执行,
        Integer nCode = (Integer) (rec_buffer[index]&0xFF);
        Integer nYKCtrl= (Integer) (nCode&0x01);
        Integer selFlag = (nCode>>7)&0x01;   //选择取最高位
        Integer commit_flag = nYKCtrl&0x01;                //最低位,0:合闸,1:分闸

        //查找遥控点号是否配置
       /* yk_trans = null;
        yk_vo = null;
        if (ykAddr > 0x6000){
            Integer transNO = ykAddr - 0x6000;
            MyYKTrans ykTrans = gather_device.getTransYK(transNO);
            if (null != ykTrans){
                yk_trans = ykTrans;
                IDevice device = DeviceContainer.getSinTon().getItem(yk_trans.getTrans_info().getDevice_no());
                if (null != device){
                    yk_vo = device.getYK(yk_trans.getTrans_info().getYk_no());
                }

            }
            else{
                SwitchState(SESSION_STATE_ABORT);
                return;
            }
        }
        else{
            SwitchState(SESSION_STATE_ABORT);
            return;
        }*/

        //转发的遥控点号未配置
      /*  if (null == yk_trans || yk_vo == null)
        {
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_INFO_ADDR_ERR,ykAddr,selFlag,yk_flag);
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //传送原因错误
        if (bytCot != MyIEC104TransGather.COT_ACT){
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_INFO_COT_ERR,ykAddr,selFlag,yk_flag);
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //判断是否为遥控选择,不是则否认
        if ( selFlag != 1){
            Integer NCot = (bytCot|0x40);    //传送原因第6位置1，否认确认
            ackYKCmd(yk_data_type, NCot,ykAddr,selFlag,yk_flag);
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //获取遥控对象
        IDevice device = DeviceContainer.sinTon.getItem(yk_trans.getTrans_info().getDevice_no());
        Integer sn = CommandContainer.getInstance().getNewSN();
        cur_command = new MyYKCommand(device,sn,yk_vo,yk_flag);
        CommandContainer.getInstance().AddNewCommand(cur_command);
        */
        SwitchState(SESSION_STATE_PREPARE);

    }
    //状态机:就绪状态
    private void state_prepared(byte[] rec) {

        if (cur_command == null
                || cur_command.isExpired()
                || cur_command.IsNeedDispose()
            ){

            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //检查是否选择成功
        if (cur_command.getState() == MyCommand.STATE_PREPARE){

      //      Integer paramAddr = param_trans.getTrans_info().getTrans_no()+0x6000;
            //   ackYKCmd(param_data_type, MyIEC104TransGather.COT_ACTCON,paramAddr,1,param_flag);
            SwitchState(SESSION_STATE_COMFIRM);
        }

    }

    //状态机:等待确认状态,等待用户执行或者取消命令
    private void state_confirm(byte[] rec) {

        //检查等待是否超时
      /*  if (cur_command == null || cur_command.isExpired() || param_trans == null){
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        if(rec == null || rec.length < 16){
            return;
        }

        //提取数据类型
        Integer index = 6;
        byte bytDataType = rec[index++];
        index++;

        //提取传送原因
        byte bytCot = rec_buffer[index++];
        index++;

        //跳过公共地址
        index++;
        index++;

        //提取遥控地址
        index = 12;
        Integer ykAddr = (Integer) (rec_buffer[index+2]&0xFF);
        ykAddr <<= 8;
        ykAddr += (Integer) (rec_buffer[index+1]&0xFF);
        ykAddr <<= 8;
        ykAddr += (Integer) (rec_buffer[index]&0xFF);
        index += 3;

        //遥控操作类型:选择还是执行,
        Integer ykCode = (Integer) (rec_buffer[index]&0xFF);
        Integer nYKCtrl= (Integer) (ykCode&0x01);
        Integer selFlag = (ykCode>>7)&0x01;   //选择取最高位
        param_flag = nYKCtrl&0x01;                //最低位,0:合闸,1:分闸

        //判断数据类型
        if(bytDataType != yk_data_type)
        {
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_INFO_TYPE_ERR,ykAddr,1,yk_flag);
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //判断遥控号是否正确
        boolean hasAddrInvalid = false;
        if (ykAddr > 0x6000){
            Integer nAddr = ykAddr - 0x6000;
            if (nAddr != yk_trans.getTrans_info().getTrans_no()){
                hasAddrInvalid = true;
            }
        }
        else{
            hasAddrInvalid = true;
            return;
        }
        if (hasAddrInvalid){
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_INFO_ADDR_ERR,ykAddr,selFlag,yk_flag);
            SwitchState(SESSION_STATE_ABORT);
            return;
        }

        //判断是执行遥控还是取消遥控
        if(bytCot == MyIEC104TransGather.COT_ACT){

            MyCommandMessage msg = new MyCommandMessage(MyCommandMessage.CMD_MSG_COMMIT,"");
            cur_command.onMessage(msg);
            SwitchState(SESSION_STATE_COMMITTING);
        }
        else if(bytCot == MyIEC104TransGather.COT_DEACT){
            MyCommandMessage msg = new MyCommandMessage(MyCommandMessage.CMD_MSG_CANCEL,"");
            cur_command.onMessage(msg);
            cancel_flag = true;
            SwitchState(SESSION_STATE_COMMITTING);
        }*/

    }

    //状态机:就绪状态,等待用户执行或者取消命令
    private void state_committing(byte[] rec) {

  /*      MyYKCommand ykCmd = (MyYKCommand)cur_command;
        if (ykCmd == null
                || ykCmd.isExpired()
                || ykCmd.IsNeedDispose()
                || yk_vo == null){

            SwitchState(SESSION_STATE_PREPARE);
            return;
        }

        //用户取消选择
        if(cur_command.isCancel()){
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_DEACTON,yk_trans.getTrans_info().getTrans_no()+0x6000,0,yk_flag);
            SwitchState(SESSION_STATE_CMPLT);
            return;
        }

        //检查是否选择成功
        if (ykCmd.yk_success){

            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_ACTCON,yk_trans.getTrans_info().getTrans_no()+0x6000,0,yk_flag);
            ackYKCmd(yk_data_type, MyIEC104TransGather.COT_ACTTERM,yk_trans.getTrans_info().getTrans_no()+0x6000,0,yk_flag);
            SwitchState(SESSION_STATE_CMPLT);
            return;
        }*/
    }




    //回调函数
    @Override
    public void callTick(byte[] rec){

        switch (session_state){
            case SESSION_STATE_INIT:
            {
                state_init();
                break;
            }
            case SESSION_STATE_PREPARE:       //选择就绪状态
            {
                state_prepared(rec);
                break;
            }
            case SESSION_STATE_COMFIRM:       //等待用户执行获取取消操作
            {
                state_confirm(rec);
                break;
            }
            case SESSION_STATE_COMMITTING:   //执行或者取消中
            {
                state_committing(rec);
                break;
            }

        }

    }
}
