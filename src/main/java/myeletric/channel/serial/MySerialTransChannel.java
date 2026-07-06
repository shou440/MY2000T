package myeletric.channel.serial;


import myeletric.common.utils.CommonFun;
import myeletric.gather.MyGather;
import myeletric.log.MyLog;

//串口通道（从机模式）
public class MySerialTransChannel extends  MySerialChannel{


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

            try {
                Thread.sleep(10);

                if (queue_send.size() > 0) {

                    MySerialData msg = queue_send.poll();
                    if (null != msg){
                        serial_port.writeBytes(msg.data,msg.data.length);

                        //记录调试报文
                        MyLog.getSinTon().logCode(channel_no,1,msg.data);
                    }
                }
            }catch (Exception ex){

                MyLog.getSinTon().log("Channel Send data Exception:"+channel_name+","+ex.getMessage()+"\n");
            }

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
    public void readFunc() {

        while(is_working){


            try{

                Thread.sleep(10);

                //发送数据后等待有数据
                int nTimeout = time_out;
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

                            //记录调试报文
                            MyLog.getSinTon().logCode(channel_no,0,rec);

                            //判断该网关本通道还是其他通道的透传网关
                            if (gather_lst.size()  != 0){
                                MyGather gather = gather_lst.get(0);
                                if (null != gather){
                                    gather.onReceived(rec);
                                }
                            }
                        }
                    }//while
                }//if
        }
        catch (Exception ex){

        }

        }

    }

}
