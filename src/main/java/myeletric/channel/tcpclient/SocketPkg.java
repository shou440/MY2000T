package myeletric.channel.tcpclient;


import java.nio.channels.SocketChannel;

//Socket数据包
public class SocketPkg {

    public SocketChannel server_socket = null;
    public byte[]        data;

    public SocketPkg(SocketChannel channel1, byte[] dat)
    {
        server_socket = channel1;
        data = dat;
    }
}
