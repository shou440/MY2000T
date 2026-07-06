package myeletric.channel;

public class MyChannelRecThread extends Thread {

    private MyChannel channel = null;

    public MyChannelRecThread(MyChannel channelTmp)
    {
        channel = channelTmp;
    }

    @Override
    public void run() {

        if (null != channel)
        {
            channel.readFunc();
        }
    }
}
