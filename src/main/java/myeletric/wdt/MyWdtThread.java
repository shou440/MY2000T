package myeletric.wdt;

public class MyWdtThread  extends  Thread{

    private MyWdt myWdt=null;

    public MyWdtThread(MyWdt myWdt){
        this.myWdt=myWdt;
    }

    @Override
    public void run() {

        if (null != myWdt)
        {
            myWdt.clearWDT();
        }
    }
}
