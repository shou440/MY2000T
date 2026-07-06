package myeletric.manage;

import java.net.ServerSocket;

public class ManageWorkThread extends Thread {

    private ManageStub manageStub = null;
    private ServerSocket serverSocket = null;

    public ManageWorkThread(ManageStub stub)
    {
        manageStub = stub;
    }

    @Override
    public void run() {

        if (null != manageStub)
        {
            manageStub.workFunc();
        }
    }
}
