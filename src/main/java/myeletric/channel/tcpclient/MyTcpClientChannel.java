package myeletric.channel.tcpclient;

import myeletric.channel.MyChannel;
import myeletric.common.utils.CommonFun;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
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

public class MyTcpClientChannel extends MyChannel {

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
    private   LinkedBlockingQueue<SocketPkg>             queue_send = new LinkedBlockingQueue<SocketPkg>();
    private   LinkedBlockingQueue<SocketPkg>             queue_rec = new LinkedBlockingQueue<SocketPkg>();
    private   Selector                                   selector = null;
    private   LinkedBlockingQueue<MyTcpServerConnection> queue_new_server = new LinkedBlockingQueue<MyTcpServerConnection>();
    private   Map<String,MyTcpServerConnection>          connection_map=new HashMap<String,MyTcpServerConnection>();
    protected ReentrantLock                              connection_lock = new ReentrantLock();
    private   boolean                                    b_needReset = false;
    protected ArrayList<MyTcpServerConnection>           lst_connection = new ArrayList<>();

    //带信息的构造函数
    public MyTcpClientChannel( )
    {

    }

    public Selector getSelector(){
        return selector;
    }

    /*
       @ 函数名称:   getServer
       @ 说明:      根据IP地址和端口号获取服务器对象
       @ 参数:      无
       @ 返回值:    服务器对象
       @ 作者:      zxr
       @ 日期:      2026-3-16
     */
    public MyTcpServerConnection  getConnection(String sKey)
    {
        MyTcpServerConnection server = null;
        try
        {
            connection_lock.lock();
            server = connection_map.get(sKey);
        }
        catch (Exception ex)
        {
        }
        finally {
            connection_lock.unlock();
        }

        return server;
    }

    /*
      @ 函数名称:   getServer
      @ 说明:      根据IP地址和端口号获取服务器对象
      @ 参数:      无
      @ 返回值:    服务器对象
      @ 作者:      zxr
      @ 日期:      2026-3-16
    */
    public MyTcpServerConnection  getConnection(int nGatherNO)
    {
        for(int i = 0; i< lst_connection.size(); i++){

            MyTcpServerConnection connection = lst_connection.get(i);
            if (null != connection && connection.device_no == nGatherNO)
            {
                return connection;
            }
        }

        return null;
    }

    /*
      @ 函数名称:   onGatherReset
      @ 说明:      数据网关复位
      @ 参数:      obj,数据对象
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-16
      */
    @Override
    public void onGatherReset(MyGather gather) {

        if (null != gather && gather.getDevice() != null){

            String sErr = String.format("采集网关:%s复位重启\n",gather.getDevice().device_name);
            MyLog.getSinTon().log(sErr);


            MyTcpServerConnection connection = getConnection(gather.getDevice().device_no);
            connection.resetGather();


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
            MyTcpServerConnection connection = getConnection(nGather);
            if (null != connection){

                connection.SendData(data);
            }
        }
        catch (Exception ex)
        {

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

        if (selector != null) {

            try {
                selector.close();
                for(int i = 0; i < gather_lst.size(); i++){
                    MyGather gather = gather_lst.get(i);
                    MyTcpServerConnection connection = getConnection(gather.getDevice().device_no);
                    if (null != connection){
                        connection.CloseConnection();
                    }
                }
            }
            catch (Exception ex){

            }
        }

        try
        {
            b_needReset = false;
            working = true;
            super.start();

            selector = Selector.open();

            //启动每个数据网关
            for(int i = 0; i < gather_lst.size(); i++){
                MyGather gather = gather_lst.get(i);
                if (null != gather){

                    try{
                        MyTcpServerConnection connection = new MyTcpServerConnection(gather,this);
                        connection.connectServer(selector);
                        connection_map.put(connection.connectionKey(),connection);
                        lst_connection.add(connection);
                    }
                    catch (Exception ex){
                        log("数据网关:"+gather.getDevice().device_name+"，启动异常,"+ex.getMessage());
                    }
                }
            }

            MyLog.getSinTon().log(channel_name+"通道启动\n");
        }
        catch (Exception ex)
        {
            log("启动异常,"+ex.getMessage());
        }

    }


    /*
    @ 函数名称:   onRec
    @ 说明:      数据接收函数
    @ 参数:      无
    @ 返回值:    true:连接成功,false:连接失败
    @ 作者:      zxr
    @ 日期:      2023-10-12
   */
    @Override
    public void OnReceived(Object data) {

        //提取当前的Gather

    }


    //停止通道
    @Override
    public void stop() {

        try
        {
            working = false;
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

        while (working && !b_needReset) {

            try
            {
                Thread.sleep(10);

                int nCount = lst_connection.size();
                for (int i = 0; i < nCount; i++) {
                    MyTcpServerConnection connection = lst_connection.get(i);
                    if (null != connection) {
                        connection.callTick();
                    }
                }
            }
            catch (Exception ex)
            {

            }

            int nCounter = 0;
            SocketPkg pkg = null;
            try {

                while(queue_send.size() > 0)
                {
                    pkg = queue_send.poll();
                    if (null != pkg && pkg.server_socket != null && pkg.data != null) {

                        ByteBuffer sendBuffer1 = ByteBuffer.allocate(pkg.data.length);
                        sendBuffer1.put(pkg.data);
                        sendBuffer1.flip();
                        pkg.server_socket.write(sendBuffer1);

                        //记录调试报文
                        if (null != pkg.data && pkg.data.length > 0){
                            MyLog.getSinTon().logCode(channel_no,1,(byte[])pkg.data);
                        }

                    }
                }

            } catch (Exception ex) {

                if (null != pkg && pkg.server_socket != null){

                    try{
                        pkg.server_socket.close();
                    }
                    catch (Exception ex2){

                    }
                }


            }
        }

    }


    private void ReadTick()
    {
        String sGatherKey = "";
        SocketChannel socketChannel = null;
        MyTcpServerConnection serverConnection = null;
        SelectionKey key = null;
        try
        {
            // 进行选择
            int n = selector.selectNow();
            int  nCounter = 0;


            if (n > 0)
            {
                // 获取以选择的键的集合
                Iterator iterator = selector.selectedKeys().iterator();

                while (iterator != null && iterator.hasNext())
                {
                    if (nCounter++ > 20)        //每5次释放控制权
                    {
                        nCounter = 0;
                        try{
                            Thread.sleep(10);
                        }
                        catch (Exception ex)
                        {

                        }
                    }
                    key = (SelectionKey) iterator.next();

                    // 必须手动删除
                    iterator.remove();

                    if (key == null){
                        continue;
                    }

                    //新的连接到服务器
                    if (key.isConnectable())
                    {
                        socketChannel =  (SocketChannel) key.channel();
                        if (null == socketChannel)//接收到连接事件后，完成连接
                        {
                            return;
                        }

                        sGatherKey = socketChannel.getRemoteAddress().toString();
                        if (socketChannel.isConnectionPending()) {
                            socketChannel.finishConnect();
                        }

                        MyLog.getSinTon().log("网关:"+sGatherKey+"已连接\n");

                        serverConnection = getConnection(sGatherKey);
                        if (null != serverConnection)
                        {
                            serverConnection.onConnected(socketChannel);

                        }
                    }
                    else if (key.isReadable())
                    {
                        socketChannel = (SocketChannel) key.channel();
                        sGatherKey = socketChannel.getRemoteAddress().toString();
                        serverConnection = getConnection(sGatherKey);
                        if (serverConnection == null){
                            return;
                        }

                        ByteBuffer buffer = (ByteBuffer) key.attachment();     // 获取到该channel关联的buffer
                        socketChannel.read(buffer);                            // 将 channel 中的数据读入到 Buffer 中
                        int len = buffer.position();
                        if (len == 0){                      //断开连接
                            //  gather.onDisConnected(socketChannel);
                            return;
                        }

                        byte[] rec = new byte[len];
                        buffer.rewind();
                        buffer.get(rec);
                        buffer.clear();

                        //记录调试报文
                        if (rec.length > 0){

                            MyLog.getSinTon().logCode(channel_no,0,(byte[])rec);
                        }

                        serverConnection.onReceive(rec);



                    }

                }
            }
        } catch (Exception ex)
        {

            MyLog.getSinTon().log(sGatherKey+"网关异常:"+ex.getMessage()+"\n");

            if (serverConnection != null){                           //通知网关连接断开
                serverConnection.onDisConnected(null);
            }

            if (key != null){                             //取消selector
                try{
                    key.cancel();
                }
                catch (Exception ex1){
                    MyLog.getSinTon().log(sGatherKey+"网关异常:"+ex.getMessage()+"\n");
                }
            }

            //关闭通道
            MyLog.getSinTon().log("关闭通道并重启:"+channel_name+"\n");
            start();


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

        while (working || !b_needReset) {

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
