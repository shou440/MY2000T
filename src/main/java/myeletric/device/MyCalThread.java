package myeletric.device;

import myeletric.channel.MyChannel;

public class MyCalThread  extends Thread{


    @Override
    public void run() {

       MyDeviceContainer.getSinTon().calFun();
    }
}
