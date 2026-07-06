package myeletric.command;

import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyYK;
import myeletric.log.MyLog;

public class MyYKCommand  extends  MyCommand{

    public MyYK yk_item = null;

    public Integer   yk_code  = 0;   //0为合，1:分

    public boolean  yk_success = false;

    public MyYK getYKInfo(){
        return  yk_item;
    }



    public MyYKCommand(MyDevice device, Integer cmdSN, MyYK ykVo, int ykCode) {

        this.command_sn = cmdSN;
        this.start_tick = CommonFun.GetTick();
        this.expired_tick = this.start_tick+ykVo.getSel_timeout();
        this.last_tick = this.start_tick;
        this.cmd_device = device;
        yk_item  = ykVo;
        yk_code = ykCode;
    }



    @Override
    public Integer getCommandType() {
        return MyCommand.COMMAND_YK;
    }

    @Override
    public void saveResult(boolean bRet) {

        try {
            if (null == cmd_device){
                return;
            }
            yk_success = bRet;
            String sOperation = "";
            String sYKName = "";
            if (yk_code == 0){
                sOperation = "遥控合";
            }
            else {
                sOperation = "遥控分";
            }

            String sMsg = "设备:"+cmd_device.device_name+",控点:"+yk_item.getYk_name()+",操作:"+sOperation+"，结果:";
            if (bRet){
                sMsg = sMsg+"成功";
            }
            else{
                sMsg = sMsg+"失败";
            }

            MyLog.getSinTon().log(sMsg);


        }catch (Exception ex){

        }
        if (bRet){

        }

    }
}
