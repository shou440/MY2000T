package myeletric.channel.tcpclient;

import myeletric.common.utils.CommonFun;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.concurrent.LinkedBlockingQueue;

public class MyTcpServerConnection {

    private final static int STATE_INIT          = 0x00;
    private final static int STATE_SESSION       = 0x01;


    /************************************************************************************************************************************************************
     *                                                      变量定义
     * 1、server_ip，服务器端IP地址
     * 2、port，工作线程池，用于处理采集器的接收线程
     * 3、device_no，关联的设备号
     * 4、channel,所属通道对象
     * 3、selector，选择器
     * 4、socket_channel，服务器连接句柄
     * 5、buffer，数据接收缓冲
     * 6、queue_rec，数据接收队列
     * 7、link_state，链路状态
     * 5、m_isLinkReset，网络连接重置标志
     *************************************************************************************************************************************************************/
    protected  String                         server_ip = "";
    protected  Integer                        port = 0;
    protected  int                            device_no = 0;
    protected  MyTcpClientChannel             channel = null;
    private    SocketChannel                  socket_channel = null;
    private    Selector                       selector=null;
    private    ByteBuffer                     buffer = ByteBuffer.allocate(4048);
    protected  LinkedBlockingQueue<byte[]>    queue_rec = new LinkedBlockingQueue<byte[]>();
    protected  int                            link_state = STATE_INIT;
    protected  int                            m_nLastConnectTick  = CommonFun.GetTick();
    protected  int                            m_nLastRecTick      = CommonFun.GetTick();
    protected  boolean                        m_isLinkReset       = true;
    protected  SelectionKey                   selectionKey = null;
    protected  MyGather                       gather = null;
    protected  boolean                        need_reset = false;
    protected  boolean                        has_connnected = false;

    public MyTcpServerConnection(MyGather gatherItem,MyTcpClientChannel tcpClientChannel)
    {
        if (null != gatherItem && gatherItem.getDevice() != null){
            device_no = gatherItem.getDevice().device_no;
        }
        gather = gatherItem;
        channel = tcpClientChannel;
    }

    public SocketChannel getSocket(){

        return socket_channel;
    }

    /*
       @ 函数名称:   serverKey
       @ 说明:      获取服务器连接的映射Key
       @ 参数:      无
       @ 返回值:    数据网关的Key，由ip+port字符串组成
       @ 作者:      zxr
       @ 日期:      2026-3-18
    */
    public String connectionKey() {

        String sKey  = "/"+server_ip+":"+port.toString();
        return sKey;
    }

    /*
       @ 函数名称:   log
       @ 说明:      记录日志
       @ 参数:      sMsg,消息
       @ 返回值:    数据网关的Key，由ip+port字符串组成
       @ 作者:      zxr
       @ 日期:      2026-3-18
    */
    public void log(String sMsg) {

        MyLog.getSinTon().log(sMsg);
    }


    /*
       @ 函数名称:   log
       @ 说明:      记录日志
       @ 参数:      sMsg,消息
       @ 返回值:    数据网关的Key，由ip+port字符串组成
       @ 作者:      zxr
       @ 日期:      2026-3-18
    */
    public void resetGather( ) {

        need_reset = true;
        has_connnected = false;


    }

    /*
        @ 函数名称:   connectServer
        @ 说明:      连接服务器
        @ 参数:      1、selector,通道的NIO选择器
        @ 返回值:    true:连接成功,false:连接失败
        @ 作者:      zxr
        @ 日期:      2023-10-12
     */
    public boolean connectServer(Selector channelSelector){

        if (channel == null || gather == null || gather.getDevice() == null){
            return false;
        }

        m_nLastConnectTick = CommonFun.GetTick();


        //如果之前有未关闭连接，则先关闭
        if (null != socket_channel)
        {
            try{

                socket_channel.close();
                if (null != selector)
                {
                    //  selector.close();
                }
            }
            catch (Exception ex){
                log(ex.getMessage());
            }
        }

        try {

            server_ip = gather.getDevice().dest_ip;
            port = gather.getDevice().dest_port;

            InetSocketAddress isa = new InetSocketAddress(server_ip, port);

            //如果之前的key未取消，则要取消之前的key
            if (selectionKey != null){
                selectionKey.cancel();
            }

            selector = channelSelector;
            socket_channel  = SocketChannel.open();
            // socket_channel.setOption(StandardSocketOptions.,1000);
            socket_channel.configureBlocking(false);
            socket_channel.connect(isa);
            selectionKey =    socket_channel.register(selector,  SelectionKey.OP_CONNECT ,buffer);

            String sMsg = "TcpClient网关连接服务器:"+server_ip+":"+port.toString();
            log(sMsg);

            return true;
        }
        catch (Exception ex)
        {
            String sMsg ="启动异常:"+ex.getMessage();
            log(sMsg);
        }

        return false;
    }

    /*
        @ 函数名称:   SendData
        @ 说明:      发送数据
        @ 参数:      1、data,发送数据数据字节
        @ 返回值:    无
        @ 作者:      zxr
        @ 日期:      2023-10-12
     */
    public void SendData(Object data) {

        byte[] sendByt = (byte[])data;
        if (null == sendByt || socket_channel == null)
        {
            return;
        }

        try{

            ByteBuffer sendBuffer1 = ByteBuffer.allocate(sendByt.length);
            sendBuffer1.put(sendByt);
            sendBuffer1.flip();
            socket_channel.write(sendBuffer1);

            MyLog.getSinTon().logCode(channel.channel_no, 1,(byte[])sendByt);
        }
        catch (Exception ex){
            log(ex.getMessage());
            MyLog.getSinTon().log("通道网络异常:"+ex.getMessage()+"\n");
        }


    }

    /*
        @ 函数名称:   onReceive
        @ 说明:      接收数据
        @ 参数:      1、data,接收数据数据字节
        @ 返回值:    无
        @ 作者:      zxr
        @ 日期:      2026-3-21
     */
    public void onReceive(Object data) {

        byte[] rec = (byte[])data;
        if (null != rec)
        {
            try{
            //    queue_rec.put(rec);
              //  CodePakageContainer.getSinton().addCode(rec,getDeviceNO(),"",false);
                m_nLastRecTick = CommonFun.GetTick();

                //回调采集器的接收函数
                if(gather != null){
                    gather.onReceived(data);
                }
            }
            catch (Exception ex)
            {
            }
        }
    }

    /*
        @ 函数名称:   fetchRec
        @ 说明:      从接收队列缓冲中提起一个接收数据
        @ 参数:      无
        @ 返回值:    接收数据
        @ 作者:      zxr
        @ 日期:      2023-10-12
     */
    public Object fetchRec() {

        byte[] rec = null;

        try{
            rec = queue_rec.poll();
        }
        catch (Exception ex)
        {
        }

        return  rec;
    }

    /*
        @ 函数名称:   CloseConnection
        @ 说明:      关闭连接
        @ 参数:      无
        @ 返回值:    接收数据
        @ 作者:      zxr
        @ 日期:      2026-3-21
     */
    public void CloseConnection()
    {
        if(socket_channel != null){

            try {
                socket_channel.close();
                socket_channel = null;
                m_nLastConnectTick = CommonFun.GetTick();
                String sMsg = "关闭TcpClient网关:"+server_ip+":"+port.toString()+"\n";
                log(sMsg);

            }catch (Exception ex){
                System.out.println("关闭网关连接失败:"+ex.getMessage()+"\n");

            }
        }
    }

    /*
       @ 函数名称:   onDisConnected
       @ 说明:      连接断开回调函数
       @ 参数:      1、obj,连接通知的数据对象
       @ 返回值:    无
       @ 作者:      zxr
       @ 日期:      2026-3-21
   */
    public void onDisConnected(Object obj) {

        try{
            CloseConnection();
            resetGather();
        }
        catch (Exception ex){

        }
    }

    /*
    @ 函数名称:   onConnected
    @ 说明:      连接回调函数
    @ 参数:      1、obj,连接通知的数据对象
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2024-6-7
    */
    public void onConnected(Object channel)
    {
        //连接前要释放前面的连接
        try {

            has_connnected = true;
            socket_channel = (SocketChannel) channel;
            selectionKey =  socket_channel.register(selector, SelectionKey.OP_READ  ,buffer);

            if (null != gather){
                gather.onConnected();
            }

            String sMsg = "TcpClient连接服务器:"+server_ip+":"+port.toString()+"成功\n";
            log(sMsg);

        }
        catch (Exception ex)
        {
            String sErr = ex.getMessage();
        }

    }


    //切换状态机状态
    private void SwitchState(int nNextState)
    {

        link_state = nNextState;
        m_nLastRecTick = CommonFun.GetTick();
    }

    /*
       @ 函数名称:   State_Init
       @ 说明:      初始化状态，启动连接服务器
       @ 参数:      无
       @ 返回值:    子站对象
       @ 作者:      zxr
       @ 日期:      2024-6-7
   */
    private void State_Init()
    {


        //等待2秒后自动重新连接服务器
        if (has_connnected){

            SwitchState(STATE_SESSION);
            return;
        }

        int nGap = CommonFun.GetGap(m_nLastConnectTick);
        if (nGap > 20){

            String sMsg = "TcpClient重新连接服务器:"+server_ip+":"+port.toString()+"成功\n";
            log(sMsg);

            m_nLastConnectTick  = CommonFun.GetTick();
            if (channel != null && channel.getSelector() != null){
                connectServer(channel.getSelector());
            }

        }

    }

    /*
       @ 函数名称:   State_Session
       @ 说明:      会话状态
       @ 参数:      无
       @ 返回值:    子站对象
       @ 作者:      zxr
       @ 日期:      2024-6-7
   */
    private void State_Session()
    {
        //等待2秒后自动重新连接服务器
        if (!socket_channel.isConnected() ){
            need_reset = false;
            m_nLastConnectTick = CommonFun.GetTick();
            SwitchState(STATE_INIT);
            return;
        }

        //超时未接收到数据则关闭连接，然后等待重连
        int nGap = CommonFun.GetTick() - m_nLastRecTick;
        if (nGap > 100){
            SwitchState(STATE_INIT);
            CloseConnection();
        }


    }

    /*
      @ 函数名称:   onlineCheckTick
      @ 说明:      在线检查回调函数
      @ 参数:      无
      @ 返回值:    子站对象
      @ 作者:      zxr
      @ 日期:      2024-6-7
  */
    private void onlineCheckTick() {

        //检查接收数据超时
        int nGap = CommonFun.GetGap(m_nLastRecTick);
        if (nGap > 30){
            has_connnected  = false;

        }

        //判断是否到达复位延时
        nGap = CommonFun.GetGap(m_nLastConnectTick);
        if (nGap > 20 && !has_connnected){
            m_nLastConnectTick  = CommonFun.GetTick();
            need_reset = true;
        }


    }

    public void callTick() {

        onlineCheckTick();

        if (need_reset){
            need_reset = false;
            CloseConnection();


            //重新连接
            try{
                Thread.sleep(50);
                connectServer(selector);
            }
            catch (Exception ex){

            }

            String sGatherName = "";
            if (null != gather && gather.getDevice() != null){
                sGatherName = gather.getDevice().device_name;
            }
            MyLog.getSinTon().log("网关"+sGatherName+server_ip.toString()+":"+"连接复位重连\n");

        }
    }


}
