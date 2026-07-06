package myeletric.command;

import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.device.MyYC;
import myeletric.log.MyLog;

public class MyParamCommand extends  MyCommand{

    public MyYC yc = null;
    public boolean  param_success = false;
    public float param_value = 0.0f;



    @Override
    public String getDec() {
        return cmd_dec;
    }


    public MyParamCommand(MyDevice device, Integer cmdSN, MyYC ycItem, float fParamValue) {

        this.command_sn = cmdSN;
        this.start_tick = CommonFun.GetTick();
        this.expired_tick = this.start_tick+30;
        this.last_tick = this.start_tick;
        this.cmd_device = device;
        yc  = ycItem;
        param_value = fParamValue;


    }


    @Override
    public Integer getCommandType() {
        return MyCommand.COMMAND_PARAM;
    }

    @Override
    public void saveResult(boolean bRet) {

        if (null == yc || cmd_device == null){
            return;
        }

        try {
            param_success = bRet;

            String sYCName = yc.yc_name;
            String sValue = String.format("%f", param_value);
            String sMsg = "设备:"+cmd_device.device_name+",定值:"+sYCName+",设定:"+sValue+"，结果:";
            if (bRet){
                sMsg = sMsg+"成功";
            }
            else{
                sMsg = sMsg+"失败";
            }

            MyLog.getSinTon().log(sMsg);

        }catch (Exception ex){

        }


    }
}
