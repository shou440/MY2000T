package myeletric.channel.serial;

import com.fazecast.jSerialComm.SerialPort;
import myeletric.channel.MyChannel;
import myeletric.channel.tcpclient.SocketPkg;
import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;
import myeletric.gather.MyGather;
import myeletric.gather.MyGatherContainer;
import myeletric.log.MyHexCode;
import myeletric.log.MyLog;

import java.util.concurrent.LinkedBlockingQueue;

//串口通道(主机模式)
public class MySerialChannel extends MyChannel {

    /*******************************************************************************************************************************************************
     *                 数据定义
     *
     *  1 queue_send,发送数据缓冲
     ***************************************************************************************************************************************/
    protected LinkedBlockingQueue<MySerialData>    queue_send = new LinkedBlockingQueue<MySerialData>();
    protected SerialPort serial_port = null;
    protected boolean is_working = true;
    protected byte[]  read_buffer = new byte[1024];
    /*
      @ 函数名称:   closePort
      @ 说明:      关闭端口
      @ 参数:      无
      @ 返回值:    true:连接成功,false:连接失败
      @ 作者:      zxr
      @ 日期:      2026-4-12
     */
    private void closePort(){

        if(serial_port != null){

            try{
                serial_port.closePort();
            }
            catch (Exception ex){

            }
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

            MyGather gather = MyGatherContainer.getSinTon().getItem(nGather);
            if (null != gather){
                MySerialData sendData = new MySerialData(gather,(byte[])data);
                queue_send.put(sendData);
            }

        }
        catch (Exception ex)
        {
            need_reset = true;
            MyLog.getSinTon().log(ex.getMessage());
        }
    }

    /*
     @ 函数名称:   openPort
     @ 说明:      打开端口
     @ 参数:      无
     @ 返回值:    true:打开成功,false:打开失败
     @ 作者:      zxr
     @ 日期:      2026-4-12
    */
    public boolean openPort(){

        if (serial_port != null) {
            closePort();
        }

        try{
            serial_port = SerialPort.getCommPort(com_port);
            serial_port.setComPortParameters(port_baud, 8, SerialPort.ONE_STOP_BIT, com_parity);

            // 配置超时时间，防止读写操作永久阻塞
            serial_port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 1000, 0);
            if (serial_port.openPort()){
                MyLog.getSinTon().log("Channel("+channel_name+")Start Up"+",Serial "+com_port+" Open Success!\n");
                return true;
            }
            else{
                MyLog.getSinTon().log("Channel("+channel_name+")Start Up"+",Serial "+com_port+" Open Failed!\n");

                return true;
            }

        }
        catch (Exception ex){
            MyLog.getSinTon().log("通道"+channel_name+"启动异常"+"串口"+com_port+"异常"+ex.getMessage()+"\n");
            return false;
        }

    }

    /*
    @ 函数名称:   start
    @ 说明:      打开端口
    @ 参数:      无
    @ 返回值:    true:打开成功,false:打开失败
    @ 作者:      zxr
    @ 日期:      2026-4-12
   */
    @Override
    public void start(){

        if (!openPort()){
            MyLog.getSinTon().log("Open Channel Exception:"+channel_name+",Serial "+com_port+" Open Failed!\n");
        }

        super.start();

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

        while(is_working){

            try{


                Thread.sleep(10);

                if (queue_send.size() > 0) {


                    serial_port.flushIOBuffers();
                    MySerialData msg = queue_send.poll();
                    if (msg != null
                            && msg.gather != null
                            && msg.gather.getDevice() != null
                            && msg.data != null
                            && msg.data.length > 0){

                        int nLen =   serial_port.writeBytes(msg.data,msg.data.length);

                      if (nLen <= 0){
                          continue;
                      }



                      //记录调试报文
                      MyLog.getSinTon().logCode(channel_no,1,msg.data);
                      MyGather gather = msg.gather;
                      Thread.sleep(30);

                      //发送数据后等待有数据
                     int nTimeout = time_out;
                     nTimeout = 1000;
                     long tmTick = CommonFun.GetMsTick();
                     long gap = 0;
                     while(gap < nTimeout){

                         gap  = CommonFun.GetMsGap(tmTick);

                        if (serial_port.bytesAvailable() <= 0){
                            Thread.sleep(10);
                        }
                        else{

                            int nReadLen = serial_port.readBytes(read_buffer,read_buffer.length);
                            if (nReadLen > 0){
                                byte[] rec = new byte[nReadLen];
                                System.arraycopy(read_buffer,0,rec,0,nReadLen);

                                //判断该网关本通道还是其他通道的透传网关
                                if (gather.getDevice().channel_no == channel_no){  //本通道
                                    gather.onReceived(rec);
                                    //记录调试报文
                                    MyLog.getSinTon().logCode(channel_no,0,rec);
                                }else{
                                    gather.onBypassReceived(rec);
                                    //记录调试报文
                                    MyLog.getSinTon().logCode(channel_no,0,rec);
                                }
                            }
                            break;
                        }//while
                     }//if
                    }//
                }
            }
            catch (Exception ex){

            }
        }

    }
}
