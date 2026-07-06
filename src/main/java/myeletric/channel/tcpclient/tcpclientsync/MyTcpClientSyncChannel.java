package myeletric.channel.tcpclient.tcpclientsync;

import myeletric.channel.MyChannel;
import myeletric.channel.tcpclient.MyTcpClientSendPkg;
import myeletric.channel.tcpclient.MyTcpServerConnection;
import myeletric.channel.tcpclient.SocketPkg;
import myeletric.common.utils.CommonFun;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;


//TCP同步通讯通道
public class MyTcpClientSyncChannel extends MyChannel {

    /************************************************************************************************************************************************************
     *                                                      变量定义
     * 1、client_socket，客户端句柄
     * 2、queue_send，发送队列
     * 3、queue_rec，接收队列
     * 4、selector，异步IO选择器
     * 5、queue_new_server,新连接的服务器队列
     * 6、connection_map,系统的服务器连接集合
     * 7、connection_lock，服务器机集合修改锁
     *************************************************************************************************************************************************************/
    private   LinkedBlockingQueue<byte[]>             queue_rec = new LinkedBlockingQueue<byte[]>();
    protected ReentrantLock                           connection_lock = new ReentrantLock();
    private   boolean                                 b_needReset = false;
    protected Socket                                  server_socket = null;
    protected OutputStream                            out_stream = null;
    protected InputStream in_stream = null;
    byte[]    byte_read_buffer = new byte[1024];
    //带信息的构造函数
    public MyTcpClientSyncChannel( )
    {

    }

    public void Close(){

        if (null != server_socket){

            try {
                if (server_socket.isConnected())
                {
                    server_socket.close();

                }

                if(out_stream != null){
                    out_stream.close();
                }

                if (in_stream != null){
                    in_stream.close();
                }

            }
            catch (Exception e){

            }

        }
    }


    /*
       @ 函数名称:   connectServer
       @ 说明:      连接服务器
       @ 参数:      无
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2026-4-20
     */
    public boolean  connectServer()
    {

        Close();

        try
        {

            SocketAddress addr = new InetSocketAddress( source_ip, source_port );
            server_socket = new Socket();
            server_socket.connect(addr);

            in_stream = server_socket.getInputStream();
            out_stream = server_socket.getOutputStream();


            return true;
        }
        catch (Exception ex)
        {
            return false;
        }

    }



    /*
       @ 函数名称:   sendData
       @ 说明:      发送数据
       @ 参数:      无
       @ 返回值:    服务器对象
       @ 作者:      zxr
       @ 日期:      2026-3-16
     */
    @Override
    public void sendData(int nGather,Object data) {

        try
        {
            if (server_socket.isConnected() && out_stream != null){
                out_stream.write((byte[])data);
                out_stream.flush();

                //记录调试报文
                MyLog.getSinTon().logCode(channel_no,1,(byte[])data);
            }
        }
        catch (Exception ex)
        {
            need_reset = true;
            MyLog.getSinTon().log(ex.getMessage());
        }
    }

    /*
   @ 函数名称:   start
   @ 说明:      启动通道,创建每个连接，然后连接服务器
   @ 参数:      无
   @ 返回值:    true:连接成功,false:连接失败
   @ 作者:      zxr
   @ 日期:      2026-3-18
  */
    @Override
    public void start() {

        try
        {
            super.start();
            connectServer();
        }
        catch (Exception ex)
        {
            log("启动异常,"+ex.getMessage());
        }

    }





    //停止通道
    @Override
    public void stop() {

        try
        {

            Thread.sleep(1000);

        }
        catch (Exception ex)
        {

        }
    }

    /*
       @ 函数名称:   sendFunc
       @ 说明:      发送数据线程
       @ 参数:      无
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2026-3-20
    */
    @Override
    public void sendFunc() {


    }


    private void ReadTick()
    {
        String sGatherKey = "";
        SocketChannel socketChannel = null;
        MyTcpServerConnection serverConnection = null;
        SelectionKey key = null;
        try
        {
            int bytesRead = in_stream.read(byte_read_buffer);
            if (bytesRead == -1){
                return;
            }

            byte[] rec = new byte[bytesRead];
            System.arraycopy(byte_read_buffer, 0, rec, 0, bytesRead);
           // queue_rec.put(rec);

            this.OnReceived(rec);

            last_rec_tick = CommonFun.GetMsTick();
        }
        catch (Exception ex)
        {


        }
    }

    /*
      @ 函数名称:   checkChannel
      @ 说明:      检查通道是否需要重新连接
      @ 参数:
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-16
      */
    @Override
    public void checkChannel() {

        if (server_socket == null){
            return;
        }
        long nMsGap = CommonFun.GetMsGap(last_rec_tick);

        if (nMsGap > time_out || !server_socket.isConnected()){
            b_needReset = true;
        }

        nMsGap = CommonFun.GetMsGap(last_reset_tick);

        if (nMsGap > check_gap ){
            last_reset_tick = CommonFun.GetMsTick();
            connectServer();
        }



    }

    /*
       @ 函数名称:   readFunc
       @ 说明:      读取数据线程函数
       @ 参数:      无
       @ 返回值:    true:连接成功,false:连接失败
       @ 作者:      zxr
       @ 日期:      2023-10-12
     */
    @Override
    public  void readFunc() {

        while (true || !b_needReset) {

            try
            {
                Thread.sleep(10);

                ReadTick();

            }
            catch (Exception ex)
            {

            }

        }
    }

}
