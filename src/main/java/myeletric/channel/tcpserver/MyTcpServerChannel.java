package myeletric.channel.tcpserver;

import com.alibaba.fastjson.JSONObject;
import myeletric.channel.MyChannel;
import myeletric.common.utils.CommonFun;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;
import org.joda.time.DateTime;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;

public class MyTcpServerChannel extends MyChannel {

    /************************************************************************************************************************************************************
     *                                                      变量定义
     * 1、connection_work，采集器连接线程,用于检测是否在线和通道重连
     * 2、threadpool_work，工作线程池，用于处理采集器的接收线程
     * 3、selector，选择器
     * 4、queue_newGather，新增的数据采集器
     * 5、gatherMap,数据采集器映射表
     *************************************************************************************************************************************************************/
    private Selector selector = null;
    private ServerSocketChannel m_serverSocket = null;
    private SocketChannel      cur_connection = null;
    private MyGather my_gather= null;
    private LinkedBlockingQueue<MyTcpServerPakage> queue_send = new LinkedBlockingQueue<MyTcpServerPakage>();

    private DateTime tm_lastRec = DateTime.now();


    private boolean stop = false;

    //
    private boolean b_needReset = false;

    private boolean print_flag = false;


    //带信息的构造函数
    public MyTcpServerChannel()
    {




    }

    /*
    @ 函数名称:   onConnected
    @ 说明:      断链回调函数
    @ 参数:      无
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2026-3-16
 */
    @Override
    public void onDisConnected(Object obj) {

        closeConnection();
    }


    //关闭原来的连接
    public void closeConnection(){

        if (cur_connection != null){
            try{
                cur_connection.close();;
            }
            catch (Exception ex){

            }
        }

    }

    //启动服务通道
    public void setupChannel(){

        //关闭原来的连接
        closeConnection();

        //入股采集器为空则退出
        if (gather_lst == null || gather_lst.size() == 0){
            return ;
        }
        my_gather = gather_lst.get(0);


        //先关闭通道
        try{
            if (null != m_serverSocket){
                m_serverSocket.close();
            }

        }
        catch (Exception ex){

        }



        //关闭选择器
        try{
            if (null != selector){
                selector.close();
            }

        }
        catch (Exception ex){

        }


        //先关闭通道
        try{
            //判断是否为本机地址，不是则退出
            if(!CommonFun.isLocalIP(source_ip) && !source_ip.equals("0.0.0.0")){
                MyLog.getSinTon().log(source_ip+"不是本机地址\n");
                return ;
            }


            selector = Selector.open();
            m_serverSocket = ServerSocketChannel.open();
            source_ip = "0.0.0.0";
            InetSocketAddress inetSocketAddress = new InetSocketAddress(source_ip, source_port);
            m_serverSocket.socket().bind(inetSocketAddress);
            m_serverSocket.configureBlocking(false);
            m_serverSocket.register(selector, SelectionKey.OP_ACCEPT);

            Integer port = source_port;
            MyLog.getSinTon().log("启动转发服务成功:"+source_ip+":"+port.toString()+"\n");


        }
        catch (Exception ex){

            MyLog.getSinTon().log("启动通道异常:"+ex.getMessage()+"\n");
        }
    }

    //启动创建通道
    @Override
    public void  start(){

        setupChannel();

        super.start();
    }


    @Override
    public void sendData(int nGatherNO, Object data) {

        try
        {
            MyTcpServerPakage pkg = new MyTcpServerPakage(cur_connection,(byte[])data);
            queue_send.put(pkg);
        }
        catch (Exception ex)
        {
            need_reset = true;
            MyLog.getSinTon().log(ex.getMessage());
        }
    }


    public void checkChannel(){

        int nGap = CommonFun.GetGap(DateTime.now(),tm_lastRec);
        if (nGap > 60){
            b_needReset = true;
            tm_lastRec = DateTime.now();
        }
    }

    private  void printDebug(boolean printFlag, String sDebug){

        if (!printFlag){
            return;
        }
        System.out.println(sDebug+"\n");
        print_flag= false;
    }


    @Override
    public void readFunc() {

        int nCounter = 0;


        while (!stop) {
            try {

                try{
                    Thread.sleep(20);
                    nCounter++;
                    if (nCounter > 1000){
                        nCounter = 0;
                        print_flag= true;
                    }
                }
                catch (Exception ex){

                }

                //数据接收超时检查
                checkChannel();

                if (b_needReset){
                    b_needReset = false;
                    setupChannel();
                    continue;
                }

                int nLocation = 0;

                Integer nSelect = selector.select(10);
                if (nSelect > 0) {

                    nLocation = 1;

                    Set<SelectionKey> selectedKeys = selector.selectedKeys();
                    Iterator<SelectionKey> it = selectedKeys.iterator();



                    while (it.hasNext()) {

                        SelectionKey key = it.next();
                        it.remove();

                        if (!key.isValid()){
                            continue;
                        }
                        if (key.isAcceptable()){       //新连接
                            try{
                                nLocation = 2;

                                closeConnection();      //新的连接则先关闭原来的连接

                                cur_connection = m_serverSocket.accept();
                                cur_connection.configureBlocking(false);  //设置为非阻塞
                                cur_connection.register(selector, SelectionKey.OP_READ);
                                if(null != my_gather){
                                    my_gather.onConnected();
                                }

                                System.out.println("接收到转发的新连接:"+cur_connection.getRemoteAddress().toString()+"\n");
                            }
                            catch (Exception ex){

                                nLocation = 3;
                                System.out.println("连接异常:"+ex.getMessage()+"\n");
                                b_needReset = true;
                            }

                        }
                        else if (key.isReadable()){
                            SocketChannel sc = null;
                            try{
                                nLocation = 4;
                                sc = (SocketChannel) key.channel();
                                ByteBuffer readBuff = ByteBuffer.allocate(1024);

                                nLocation = 5;
                                //非阻塞的
                                int read = sc.read(readBuff);
                                nLocation = 6;
                                if (read > 0) {

                                    tm_lastRec = DateTime.now();

                                    nLocation = 7;

                                    readBuff.flip();
                                    byte[] rec = new byte[readBuff.remaining()];
                                    readBuff.get(rec);
                                    if (my_gather != null && rec != null && rec.length > 0){
                                        my_gather.onReceived(rec);
                                    }

                                    readBuff.clear();

                                    //记录调试报文
                                    MyLog.getSinTon().logCode(channel_no,0,rec);



                                }
                                else if (read < 0){
                                    key.cancel();
                                    sc.close();
                                }
                            }
                            catch (Exception ex)
                            {
                                try{
                                    if (null != sc && nLocation == 5){
                                        sc.close();
                                    }
                                }
                                catch (Exception ex1){

                                }
                                String sErr = "TcpServer通道异常:"+ex.getMessage();
                                String sLocaation = String.format("，位置:%d",nLocation);
                                sErr = sErr+sLocaation+"\n";
                                System.out.println(sErr);

                                //记录错误
                                MyLog.getSinTon().log(sErr);

                            }

                        }

                    }
                }

            } catch (Exception ex) {

            }
        }
    }


    @Override
    public void sendFunc() {

        while (true ) {


            try
            {
                Thread.sleep(100);
            }
            catch (Exception ex)
            {

            }

            int nCounter = 0;
            try {
                while(queue_send.size() > 0)
                {
                    MyTcpServerPakage pkg = queue_send.poll();
                    if (null != pkg && pkg.channel != null && pkg.data != null) {

                        ByteBuffer sendBuffer1 = ByteBuffer.allocate(pkg.data.length);
                        sendBuffer1.put(pkg.data);
                        sendBuffer1.flip();
                        pkg.channel.write(sendBuffer1);

                        //记录调试报文
                        MyLog.getSinTon().logCode(channel_no,1,pkg.data);


                        Thread.sleep(50);

                    }

                }

            } catch (Exception ex) {

            }
        }

    }


}
