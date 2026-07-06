package myeletric.gather.modbus;


import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.gather.MyGather;
import org.luaj.vm2.LuaValue;

//Modbus转发数据网关
public class MyModbusTransGather extends MyModbusGather {


    public MyModbusTransGather(MyDevice device) {
        super(device);
    }

    //接收到主站1的命令，转发给转发通道
    public void onReceived(Object obj){

        gather_state = GATHER_STATE_IDEL;

        try{

            byte[] data = (byte[]) obj;
            MyChannel tranChannel = MyChannelContainer.getSinTon().getItem(device.device_addr);
            if (null != tranChannel){
                tranChannel.sendData(device.device_no,data);
            }

        }
        catch (Exception ex){

        }

    }

    //接收到转发通道的响应数据
    public void onBypassReceived(Object obj) {
    }
}
