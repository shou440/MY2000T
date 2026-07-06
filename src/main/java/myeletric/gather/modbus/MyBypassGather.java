package myeletric.gather.modbus;

import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.device.MyDevice;
import myeletric.gather.MyGather;

//报文透传转发网关,将数据转发给另外一个通道
public class MyBypassGather extends MyGather {

    public MyBypassGather(MyDevice deviceInfo) {
        super(deviceInfo);
    }

    //接收数据后根据转发通道做转发
    public void onReceived(Object obj){

        //获取转发通道
        MyChannel bypassChannel = (MyChannel) MyChannelContainer.getSinTon().getItem(device.device_addr);
        if (bypassChannel != null) {
            bypassChannel.sendData(device.device_no,obj);
        }

    }

    //接收到透传数据，则直接转给通道发送回复
    public void onBypassReceived(Object obj) {

        sendData(obj);
    }

}
