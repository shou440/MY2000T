package myeletric.gather.modbus;

import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.gather.MyGather;

public class MyModbusGather extends MyGather {


    public MyModbusGather(MyDevice deviceInfo) {
        super(deviceInfo);
    }

    //发送数据，给数据添加CRC校验码
    @Override
    public void sendData( byte[] rec,String sCallbackFun){

        if (null == rec){
            return;
        }

        try{
            int nAddr =  0;
            if (null != device){
                nAddr = device.device_addr;
            }

            byte[] cmd = new byte[rec.length+3];
            System.arraycopy(rec, 0, cmd, 1, rec.length);
            cmd[0] = (byte)(nAddr&0xFF);
            int crcSum = CommonFun.getCRC(cmd, cmd.length-2);
            cmd[cmd.length-1] = (byte)((crcSum>>8)&0xFF);
            cmd[cmd.length-2] = (byte)((crcSum)&0xFF);

            super.sendData(cmd, sCallbackFun);

        }
        catch (Exception ex){

        }

    }
}
