package myeletric.command;

import myeletric.common.utils.CommonFun;
import myeletric.device.MyDevice;

import java.util.ArrayList;
import java.util.concurrent.LinkedBlockingQueue;

public class MyCommand {


    //命令状态
    public static final int  STATE_INIT = 0x00;
    public static final int  STATE_PREPARE = 0x01;
    public static final int  STATE_COMMITING = 0x02;
    public static final int  STATE_CMPLT = 0x03;
    public static final int  STATE_CANCEL = 0x04;
    public static final int  STATE_ABORT = 0x05;
    public static final int  STATE_DISPOSE = 0x10;

 
    //命令类型
    public static final int  COMMAND_INVALID                  = 0x00;    //无效命令
    public static final int  COMMAND_MANNER_FRESH_REAL         = 0x06;    //刷新实时数据
    public static final int  COMMAND_YKT                      =  0x07;    //遥控跳闸操作
    public static final int  COMMAND_YKH                      =  0x08;    //遥控合闸操作

    public static final int  COMMAND_READ_TIMER               =  0x09;    //读取定时器
    public static final int  COMMAND_SET_TIMER                =  0x0A;    //设置定时器

    public static final int  COMMAND_YK                       =  0x0B;    //遥控合闸操作
    public static final int  COMMAND_PARAM                    =  0x0C;    //有功调节

    protected Integer start_tick = 0;
    protected Integer command_sn = 0;
    protected Integer expired_tick = 0;
    protected Integer cmd_state = STATE_INIT;
    protected MyDevice cmd_device = null;
    protected Integer last_tick = 0;                          //上一次发送命令的时刻
    protected String  err_msg = "";
    protected String  cmd_dec="";
    protected  boolean is_cancel = false;
    protected Object   cmd_result = null;

    protected ArrayList<ICommandWatcher> lst_watcher = null;

    //用户新的命令同步消息队列
    private LinkedBlockingQueue<MyCommandMessage> queue_command_msg = new LinkedBlockingQueue<MyCommandMessage>();

    protected  int notify_expired_tick = 0;
    public MyCommand()
    {

    }

    //通知观察者对象
    public  void NotifyWatcher(Integer state,String sMsg){

        try{
            for(int i = 0; i < lst_watcher.size(); i++){
                ICommandWatcher watch = lst_watcher.get(i);
                if (null != watch){
                    watch.onCmdMsg(this,state,sMsg);
                }
            }
        }
        catch (Exception ex)
        {

        }
    }

    protected void SwitchState(int nNextState)
    {
        cmd_state = nNextState;
        last_tick = CommonFun.GetTick();

        NotifyWatcher(cmd_state,err_msg);

        //保存命令执行结果
        if (nNextState == STATE_CMPLT )
        {
            saveResult(true);
        }
        else if (nNextState == STATE_ABORT ){
            saveResult(false);
        }
    }

    //是否超时
    public boolean isExpired()
    {
        if (expired_tick < CommonFun.GetTick())
        {
            return true;
        }

        return false;
    }

    public boolean isCancel() {
        return is_cancel;
    }

    public void Cancel() {
        is_cancel = true;
    }


    public Integer getCommandType() {
        return COMMAND_INVALID;
    }

    public Integer getStartTick() {
        return start_tick;
    }


    public Integer getCommandSN() {
        return command_sn;
    }


    public Integer ExipredTick() {
        return expired_tick;
    }


    public void setExipredTick(int nTick) {
        expired_tick = nTick;
    }


    public Integer getState() {
        return cmd_state;
    }


    public String getErrMsg() {
        return err_msg;
    }

    public Object getResult() {
        return cmd_result;
    }

    public void setResult(Object result) {
        cmd_result = result;
    }

    public void addWatcher(ICommandWatcher watcher) {

        try{
            lst_watcher.add(watcher);
        }
        catch (Exception ex){

        }
    }



    public MyDevice getDevice() {
        return cmd_device;
    }


    public String getDec() {
        return cmd_dec;
    }


    /*****************************************************************************************************
     *                       state_init
     * 函数功能: 状态机(初始化状态,等待用户执行)
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    protected void state_init()
    {
        //检查命令是否已经被选择
        try{

            //判断是否超时
            if (isExpired())
            {
                err_msg = "命令执行超时";     //设置错误代码为执行超时
                SwitchState(STATE_ABORT);
                return;
            }

            //提取执行消息，检查是否执行成功
            MyCommandMessage msg  = fetchMessage();
            if (null != msg ) {

                if (msg.getMessage() == MyCommandMessage.CMD_MSG_PREPARED)
                {
                    err_msg = "命令选择完毕，已就绪";     //设置错误代码为执行超时
                    SwitchState(STATE_PREPARE);
                }
                else if (msg.getMessage() == MyCommandMessage.CMD_MSG_CMPLT)
                {
                    err_msg = "命令执行成功";     //设置错误代码为执行超时
                    notify_expired_tick = CommonFun.GetTick()+3;
                    SwitchState(STATE_CMPLT);

                }

            }

        }
        catch (Exception ex)
        {
            System.out.print("保存命令到数据库失败,错误原因:"+ex.getMessage()+"\n");
        }



    }

    /*****************************************************************************************************
     *                       state_prepare
     * 函数功能: 状态机(准备状态)
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    protected void state_prepare()
    {
        //判断是否超时
        if (isExpired())
        {
            err_msg = "命令执行超时";     //设置错误代码为执行超时
            SwitchState(STATE_ABORT);
            return;
        }

        //提取执行消息，检查是否执行成功
        MyCommandMessage msg  = fetchMessage();
        if (null != msg && msg.getMessage() == MyCommandMessage.CMD_MSG_COMMIT) {

            err_msg = "命令选择完毕，已就绪";     //设置错误代码为执行超时
            SwitchState(STATE_COMMITING);
        }

        //将命令添加到设备中
        if(null != cmd_device)
        {
            //int nCommandType = getCommandType();





            return;
        }

        SwitchState(STATE_ABORT);
    }

    /*****************************************************************************************************
     *                       state_commit
     * 函数功能: 状态机(执行中)
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    protected void state_commit()
    {
        //判断是否超时
        if (isExpired())
        {
            err_msg = "命令执行超时";     //设置错误代码为执行超时
            SwitchState(STATE_ABORT);
            return;
        }

        //判断是否超时
        if (isCancel())
        {
            err_msg = "命令执行取消";     //设置错误代码为执行超时
            SwitchState(STATE_ABORT);
            return;
        }

        //提取执行消息，检查是否执行成功
        MyCommandMessage msg  = fetchMessage();
        if (null != msg)
        {
            switch (msg.getMessage())
            {
                case MyCommandMessage.CMD_MSG_CMPLT:
                {
                    err_msg = "命令执行成功";     //设置错误代码为执行超时
                    notify_expired_tick = CommonFun.GetTick()+3;
                    SwitchState(STATE_CMPLT);
                    break;
                }
                case MyCommandMessage.CMD_MSG_ABORT:
                {
                    err_msg = msg.getErrMsg();
                    SwitchState(STATE_ABORT);
                    break;
                }
            }
        }
    }
    /*****************************************************************************************************
     *                       state_cmplt
     * 函数功能: 状态机(完成状态)
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    protected void state_cmplt()
    {
        if (CommonFun.GetTick() > this.notify_expired_tick){   //持续3秒给用户做反应
            SwitchState(STATE_DISPOSE);
        }

    }
    /*****************************************************************************************************
     *                       state_abort
     * 函数功能: 状态机(异常状态)
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    protected void state_abort()
    {
        SwitchState(STATE_DISPOSE);
    }
    /*****************************************************************************************************
     *                       CallTick
     * 函数功能: 命令状态机回调函数
     * 输入参数: 无
     * 返回值  : 无
     * 日   期 : 2020-8-31
     * 作   者 : zxr
     *
     ******************************************************************************************************/
    public void CallTick() {

        switch (cmd_state)
        {
            case STATE_INIT:
            {
                state_init();
                break;
            }
            case STATE_PREPARE:
            {
                state_prepare();
                break;
            }
            case STATE_COMMITING:
            {
                state_commit();
                break;
            }
            case STATE_CMPLT:
            {
                state_cmplt();
                break;
            }
            case STATE_ABORT:
            {
                state_abort();
                break;
            }
            case STATE_DISPOSE:
            {
                break;
            }

        }
    }

    public boolean IsNeedDispose()
    {
        if (cmd_state == STATE_DISPOSE)
        {
            return true;
        }

        return  false;

    }

    public void onMessage(MyCommandMessage msg) {

        try{
            queue_command_msg.put(msg);
        }
        catch (Exception ex)
        {

        }
    }

    public MyCommandMessage fetchMessage() {

        if (null == queue_command_msg || queue_command_msg.size() == 0)
        {
            return null;
        }

        try
        {
            MyCommandMessage msg  = queue_command_msg.poll();
            return msg;
        }
        catch (Exception ex){
            return null;
        }

    }

    //保存操作结果
    public void saveResult(boolean bRet) {

    }

}
