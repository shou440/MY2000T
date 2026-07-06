package myeletric.channel.serial;

import myeletric.gather.MyGather;

//串口发送数据
public class MySerialData {

    public MyGather gather;
    public byte[] data ;

    public MySerialData(MyGather gather, byte[] data){
        this.gather = gather;
        this.data = data;
    }
}
