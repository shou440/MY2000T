package myeletric.manage;

public class ManageSendThread  extends Thread{

    private ManageStub manageStub = null;

    public ManageSendThread(ManageStub stub)
    {
        manageStub = stub;
    }

    @Override
    public void run() {

        if (null != manageStub)
        {
            manageStub.sendFunc();
        }
    }
}
