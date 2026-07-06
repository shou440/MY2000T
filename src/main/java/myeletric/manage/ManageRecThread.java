package myeletric.manage;

import myeletric.channel.MyChannel;

import java.net.ServerSocket;

public class ManageRecThread  extends Thread{

    private ManageStub manageStub = null;
    private ServerSocket serverSocket = null;

    public ManageRecThread(ManageStub stub)
    {
        manageStub = stub;
    }

    @Override
    public void run() {

        if (null != manageStub)
        {
            manageStub.readFunc();
        }
    }
}
