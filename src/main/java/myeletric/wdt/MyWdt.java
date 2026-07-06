package myeletric.wdt;


import myeletric.channel.MyChannel;
import myeletric.channel.MyChannelContainer;
import myeletric.channel.MyChannelRecThread;
import myeletric.channel.mqtt.MyMqttChannel;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

//看门狗,一般1秒喂一次狗，10秒没喂则系统自动重启
public class MyWdt {

    public static MyWdt sinTon = null;

    private MyWdtThread wdt_thread = null;


    public static MyWdt getSinTon() {
        if (sinTon == null) {
            sinTon = new MyWdt();
        }
        return sinTon;
    }

    public void start(){

        //启动接收线程
        wdt_thread  = new MyWdtThread(this);
        wdt_thread.start();

    }

    public void clearWDT(){

        FileOutputStream wtd = null;

        try {

           /* Runtime runtime = Runtime.getRuntime();

            long usedHeap = runtime.totalMemory() - runtime.freeMemory();
            long totalHeap = runtime.totalMemory();
            long maxHeap = runtime.maxMemory();

            System.out.printf("Used Heap : %.2f MB%n", usedHeap / (1024.0 * 1024));
            System.out.printf("Total Heap: %.2f MB%n", totalHeap / (1024.0 * 1024));
            System.out.printf("Max Heap  : %.2f MB%n", maxHeap / (1024.0 * 1024));
            */

        //    wtd = new FileOutputStream("/dev/watchdog");
        //    System.out.println("Watchdog enabled!");
        } catch (Exception e) {
            e.printStackTrace();
        }


        while(true) {

            try {
            //    wtd.write('1');
             //   System.out.println("Feed watchdog.");
                Thread.sleep(1000);
            } catch (Exception e) {
                e.printStackTrace();
            }

        }

    }

}
