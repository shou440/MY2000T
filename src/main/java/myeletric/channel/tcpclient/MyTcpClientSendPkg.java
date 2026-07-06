package myeletric.channel.tcpclient;

import java.nio.channels.SocketChannel;

public class MyTcpClientSendPkg {

    public SocketChannel channel;
    public byte[]        data;

    public MyTcpClientSendPkg(SocketChannel channel1, byte[] dat)
    {
        channel = channel1;
        data = dat;
    }
}
