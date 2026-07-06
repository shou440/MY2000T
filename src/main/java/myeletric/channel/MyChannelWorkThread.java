package myeletric.channel;

public class MyChannelWorkThread extends Thread {

    private MyChannel channel = null;

    public MyChannelWorkThread(MyChannel channelTmp)
    {
        channel = channelTmp;
    }

    @Override
    public void run() {

        if (null != channel)
        {
            channel.workFunc();
        }
    }
}
