package myeletric.command;

public class MyCommandMessage {

    //消息类型
    public static final int  CMD_MSG_INVALID      = 0x00;
    public static final int  CMD_MSG_CMPLT        = 0x01;
    public static final int  CMD_MSG_ABORT        = 0x02;
    public static final int  CMD_MSG_PREPARED     = 0x03;      //控制命令被选择，已经就绪
    public static final int  CMD_MSG_COMMIT       = 0x04;      //用户发出执行命令
    public static final int  CMD_MSG_CANCEL       = 0x05;      //用户发出取消命令

    private int message_type = CMD_MSG_INVALID;
    private String err_msg = "";


    public MyCommandMessage(int msg,String errMsg)
    {
        message_type = msg;
        err_msg = errMsg;
    }

    public MyCommandMessage(int msg)
    {
        message_type = msg;
    }

    public int getMessage()
    {
        return message_type;
    }

    public String getErrMsg(){
        return err_msg;
    }
}
