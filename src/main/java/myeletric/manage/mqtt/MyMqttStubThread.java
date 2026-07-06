package myeletric.manage.mqtt;

import myeletric.channel.MyChannel;

public class MyMqttStubThread extends Thread{

    private MyMqttStub stub = null;

    public MyMqttStubThread(MyMqttStub stubTmp)
    {
        stub = stubTmp;
    }

    @Override
    public void run() {

        if (null != stub)
        {
            stub.workFunc();
        }
    }
}
