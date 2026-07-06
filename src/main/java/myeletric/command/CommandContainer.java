package myeletric.command;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class CommandContainer {

    //判断命令缓冲是否失败
  /*  private boolean has_setup = false;

    //当前最大的命令sn
    private Integer max_sn  = 0;

    //系统命令集合
    List<MyCommand> lst_command = new ArrayList<MyCommand>();

    //用户新的命令同步消息队列
    private LinkedBlockingQueue<MyCommand> new_command_queue = new LinkedBlockingQueue<MyCommand>();

    //命令消息队列
    protected LinkedBlockingQueue<MyCommandMessage> queue_new_msg = new LinkedBlockingQueue<MyCommandMessage>();


    private boolean isWorking = false;

    private boolean has_started = false;


    //任务线程
    private Thread thread_task = null;


    //单件对象
    public static CommandContainer sinTon = null;

    //获取单件对象
    public static CommandContainer getInstance()
    {
        if (null == sinTon)
        {
            sinTon = new CommandContainer();
        }

        return sinTon;
    }

    //执行遥控


    //创建新的命令
    public void AddNewCommand(MyCommand command)
    {
        try {
            if (null != command.getDevice()){             //把命令加入设备
                command.getDevice().onCommand(command);
            }
            new_command_queue.put(command);
        }
        catch (Exception ex)
        {

        }

    }


    //获取新的命令序号
    public Integer getNewSN()
    {
        int nMaxSN = max_sn+1;
        String key = "max_sn";
        max_sn = nMaxSN;
        return max_sn;

    }

    //从数据库中装载最大的命令编号
    public boolean LoadMaxSN()
    {
        max_sn = MyDbStub.getInstance().getMaxCommandSN();
        if (0 != max_sn)
        {
            return true;
        }

        return  false;
    }

    //获取命令
    public IMyCommand getCmd(Integer sn)
    {
        int i = 0;
        int nLen =  lst_command.size();
        try
        {
            for( i = 0; i < nLen;i++)
            {
                IMyCommand cmd = lst_command.get(i);
                if (null == cmd)
                {
                    continue;
                }
                Integer CmdSN = cmd.getCommandSN();
                if (CmdSN.equals(sn))
                {
                    return cmd;
                }
            }
            return null;
        }
        catch (Exception ex)
        {
            return null;
        }

    }


    public MyCommand getCmdByDevice(Integer nDeviceNO)
    {
        int i = 0;
        int nLen =  lst_command.size();
        try
        {
            for( i = 0; i < nLen;i++)
            {
                MyCommand cmd = lst_command.get(i);
                if (null == cmd || cmd.getDevice() == null )
                {
                    continue;
                }

                if (cmd.getDevice().device_no == nDeviceNO)
                {
                    return cmd;
                }
            }
            return null;
        }
        catch (Exception ex)
        {
            return null;
        }


    }


    //启动线程，回调容器里面的每个设备
    public boolean StartService()
    {
        String topic = "";

        if (has_started)
        {
            return false;
        }

        //装载最大的命令序列号
        if (!LoadMaxSN())
        {
            System.out.print("启动命令失败\n");
            // return  false;
        }

        has_started  =true;
        has_setup = true;

        //启动工作线程
        isWorking = true;
        thread_task = new Thread(this);
        thread_task.start();

        return  true;
    }

    //工作线程
    @Override
    public void run() {

        int nSleepCounter = 0;

        while (isWorking)
        {
            //去除要删除的命令
            try {
                List<MyCommand> lstDispose = new ArrayList<MyCommand>();

                //调用命令回调函数
                for(int i = 0; i < lst_command.size(); i++)
                {
                    MyCommand command = lst_command.get(i);
                    if (null != command)
                    {
                        if (!command.IsNeedDispose())
                        {
                            command.CallTick();

                            if (++nSleepCounter > 10)
                            {
                                nSleepCounter = 0;
                                Thread.sleep(20);
                            }


                        }
                        else
                        {
                            lstDispose.add(command);
                        }
                    }
                }

                //将已经完成或异常的命令从队列中删除
                for(int i = 0; i < lstDispose.size(); i++)
                {
                    MyCommand command = lstDispose.get(i);
                    if(null != command)
                    {
                        lst_command.remove(command);
                    }
                }

                //添加用户新加入的命令
                while (new_command_queue.size() > 0)
                {

                    MyCommand command = new_command_queue.poll();
                    if (null != command)
                    {
                        lst_command.add(command);
                    }
                }


                Thread.sleep(20);
            }
            catch (Exception ex)
            {

            }
        }

    }*/
}
