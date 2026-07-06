package myeletric.channel;

public class MyChannelSendThread extends Thread {

    private MyChannel channel = null;

    public MyChannelSendThread(MyChannel channelTmp)
    {
        channel = channelTmp;
    }

    @Override
    public void run() {

        if (null != channel)
        {
            channel.sendFunc();
        }
    }
}
