package myeletric.channel.tcpserver;

import java.nio.channels.SocketChannel;

public class MyTcpServerPakage {

    public SocketChannel channel;
    public byte[]        data;

    public MyTcpServerPakage(SocketChannel channel1, byte[] dat)
    {
        channel = channel1;
        data = dat;
    }
}
