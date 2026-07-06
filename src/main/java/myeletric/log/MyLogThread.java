package myeletric.log;

import myeletric.manage.ManageStub;

import java.net.ServerSocket;

public class MyLogThread extends Thread{


    @Override
    public void run() {

        MyLog.getSinTon().workFun();
    }
}
