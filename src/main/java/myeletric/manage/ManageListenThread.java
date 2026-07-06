package myeletric.manage;

import java.net.ServerSocket;

public class ManageListenThread extends Thread{

    private ManageStub manageStub = null;
    private ServerSocket serverSocket = null;

    public ManageListenThread(ManageStub stub)
    {
        manageStub = stub;
    }

    @Override
    public void run() {

        if (null != manageStub)
        {
            manageStub.listen();
        }
    }
}
