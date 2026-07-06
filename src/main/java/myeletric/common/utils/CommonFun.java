package myeletric.common.utils;

import org.joda.time.DateTime;

import java.io.*;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class CommonFun {

    //根据操作系统选择不用的配置文件路径
    public static  String getBaseDir(){

        String osName = System.getProperty("os.name");
        if (osName.contains("Windows")) {
            return "C:\\Users\\Lenovo\\Desktop\\大哥\\";
        }
        else{
            return "/home/my2000/";
        }
    }

    //获取图形文件路径
    public static  String getWeathFilePath(){

        String sDirPath = getBaseDir();

        String osName = System.getProperty("os.name");
        if (osName.contains("Windows")) {
            sDirPath = sDirPath+"weath\\";
        }
        else{
            sDirPath = sDirPath+"weath/";
        }
        return sDirPath;
    }

    //获取图形文件路径
    public static  String getMapFilePath(){

        String sDirPath = getBaseDir();

        String osName = System.getProperty("os.name");
        if (osName.contains("Windows")) {
            sDirPath = sDirPath+"mapfile\\";
        }
        else{
            sDirPath = sDirPath+"mapfile/";
        }

        System.out.println("获取图形文件"+sDirPath+"\n");
        return sDirPath;
    }

    //获取报表模板文件
    public static  String getHisTemplate(int nUser){

        String sDirPath = getBaseDir();

        String osName = System.getProperty("os.name");
        if (osName.contains("Windows")) {
            sDirPath = sDirPath+"his_template\\";
        }
        else{
            sDirPath = sDirPath+"his_template/";
        }

        String sFielName = sDirPath+String.format("%04d.json",nUser);


        return sFielName;
    }

    //获取报表模板文件
    public static  String getIndexTemplate(int nUser){

        String sDirPath = getBaseDir();

        String osName = System.getProperty("os.name");
        if (osName.contains("Windows")) {
            sDirPath = sDirPath+"his_template\\";
        }
        else{
            sDirPath = sDirPath+"index_template/";
        }

        String sFielName = sDirPath+String.format("%04d.json",nUser);


        return sFielName;
    }

    /*
        @ 获取历史数据的文件名称
        1、输入参数:
            nHisType,历史数据类型,
            1:分钟数据,目录分年、月、日
            2:小时数据，目录分年、月
            3:日(凌晨整点),目录分年
            4:月数据 5:年数据
     */
    public static  String getHisFileName(int nHisType, int nYear, int nMonth, int nDay, int nHour, int nMin, int i){

        String sDirPath = getBaseDir();
        String sSubDir = "";
        String sFileName = "";
        String sYear = String.format("%04d",nYear);
        String sMonth = String.format("%02d",nMonth);
        String sDay = String.format("%02d",nDay);
        String sHour = String.format("%02d",nHour);
        String sMin = String.format("%02d",nMin);

        boolean bWindows  = true;
        String osName = System.getProperty("os.name");
        if (!osName.contains("Windows")) {
            bWindows = false;
        }

        //根据历史数据不同存储不同的目录
        switch (nHisType){
            case 0:{       //分钟数据
                sSubDir = "min_his";
                if (bWindows){
                    sSubDir = sSubDir+"\\"+sYear+"\\"+sMonth+"\\"+sDay+"\\";
                }
                else{
                    sSubDir = sSubDir+"/"+sYear+"/"+sMonth+"/"+sDay+"/";
                }
                sFileName = sSubDir+"min_"+sHour+sMin+".his";
                break;
            }
            case 1:{       //整点数据
                sSubDir = "hour_his";
                if (bWindows){
                    sSubDir = sSubDir+"\\"+sYear+"\\"+sMonth+"\\";
                }
                else{
                    sSubDir = sSubDir+"/"+sYear+"/"+sMonth+"/";
                }
                sFileName = sSubDir+"hour_"+sDay+sHour+".his";
                break;
            }
            case 2:{       //日数据
                sSubDir = "day_his";
                if (bWindows){
                    sSubDir = sSubDir+"\\"+sYear+"\\";
                }
                else{
                    sSubDir = sSubDir+"/"+sYear+"/";
                }
                sFileName = sSubDir+"day_"+sMonth+sDay+".his";
                break;
            }
            case 3:{       //月数据
                sSubDir = "month_his";
                if (bWindows){
                    sSubDir = sSubDir+"\\"+sYear+"\\";
                }
                else{
                    sSubDir = sSubDir+"/"+sYear+"/";
                }
                sFileName = sSubDir+"month_"+sYear+sMonth+".his";
                break;
            }
            case 4:{       //年数据
                sSubDir = "year_his";
                if (bWindows){
                    sSubDir = sSubDir+"\\";
                }
                else{
                    sSubDir = sSubDir+"/";
                }
                sFileName = sSubDir+"year_"+sYear+".his";
                break;
            }
        }
        sFileName = sDirPath+sFileName;
        return sFileName;
    }

    //获取指定年月最大的天数
    //
    public static float bytes2Float(byte[] floatByts) throws IOException {

        //ByteArrayInputStream stream = new ByteArrayInputStream(floatByts);
       // DataInputStream dataInputStream = new DataInputStream(stream);
        try{
           // return dataInputStream.readFloat();

            float value = ByteBuffer.wrap(floatByts).getFloat();
            return value;
        }
        catch (Exception ex){
            return 0.0f;
        }
        finally {

            //stream.close();
           // dataInputStream.close();

        }
    }



    //转16字符车
    public static String byteArrayToHexStr(byte[] byteArray) {
        if (byteArray == null) {
            return null;
        }
        char[] hexArray = "0123456789ABCDEF".toCharArray();
        char[] hexChars = new char[byteArray.length * 3];
        for (int j = 0; j < byteArray.length; j++) {
            int v = byteArray[j] & 0xFF;
            hexChars[j * 3] = hexArray[v >>> 4];
            hexChars[j * 3 + 1] = hexArray[v & 0x0F];

            hexChars[j * 3 + 2] = ' ';
        }
        return new String(hexChars);
    }

    //插入空格
    public static String insertSpacesWithRegex(String input) {
        if (input == null) return null;
        // 匹配两个连续字符且后面还有字符的情况
        return input.replaceAll("(?<=\\G.{2})(?=.)", " ");
    }

    /**
     * 方法2：使用正则表达式处理
     * 注意：适用于中小型字符串，大文本可能有性能问题
     */
    public static String insertNewlinesWithRegex(String input) {
        if (input == null) return null;
        // 使用正则表达式在每50个字符后插入换行（最后位置不插入）
        return input.replaceAll("(?<=\\G.{20})(?=.)", "\n");
    }

    //获取指定年月最大的天数
    //
    public static int getDaysByYearMonth(int year, int month) {

        Calendar a = Calendar.getInstance();
        a.set(Calendar.YEAR, year);
        a.set(Calendar.MONTH, month - 1);
        a.set(Calendar.DATE, 1);
        a.roll(Calendar.DATE, -1);
        int maxDate = a.get(Calendar.DATE);
        return maxDate;
    }

    //获取当前时间的字符串
    public static String getTimeStr(LocalTime tm)
    {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh:mm:ss");
        String formatted = tm.format(formatter);
        return formatted;
    }




    public static int GetTick()
    {
        Timestamp stamp = new Timestamp(System.currentTimeMillis());
        long nTick = (long)stamp.getTime()/1000;
        return (int)nTick;
    }

    public static long GetMsTick()
    {
        Timestamp stamp = new Timestamp(System.currentTimeMillis());
        long nTick = (long)stamp.getTime();
        return nTick;
    }

    //将从1970年来的秒数转换成时间戳
    public static Timestamp TickToTime(int nTick)
    {
        long lTick = nTick;
        lTick *= 1000;
        Timestamp tm = new Timestamp(lTick);

        return tm;
    }



    public static int GetGap(int nCompareTick)
    {
        Timestamp stamp = new Timestamp(System.currentTimeMillis());
        long nTick = (long)stamp.getTime()/1000;
        long lCompare = nCompareTick;

        long nDelt = 0;
        if (nTick > nCompareTick)
        {
            nDelt = nTick - lCompare;
        }
        else
        {
            nDelt = lCompare - nTick;
        }
        return (int)nDelt;
    }

    public static long GetMsGap(long nCompareTick)
    {
        Timestamp stamp = new Timestamp(System.currentTimeMillis());
        long nTick = (long)stamp.getTime();
        long lCompare = nCompareTick;

        long nDelt = 0;
        if (nTick > nCompareTick)
        {
            nDelt = nTick - lCompare;
        }
        else
        {
            nDelt = lCompare - nTick;
        }
        return nDelt;
    }

    public static int GetGap(DateTime tmStart, DateTime tmEnd)
    {
        long nStart = tmStart.getMillis()/1000;
        long nEnd = tmEnd.getMillis()/1000;

        long gap = 0;
        if (nEnd > nStart)
        {
            gap = nEnd - nStart;
        }
        else
        {
            gap = nStart - nEnd;
        }

        return (int)gap;
    }

    //ascII字节转Byte
    private static byte asc_to_bcd(byte asc) {
        byte bcd;

        if ((asc >= '0') && (asc <= '9'))
            bcd = (byte) (asc - '0');
        else if ((asc >= 'A') && (asc <= 'F'))
            bcd = (byte) (asc - 'A' + 10);
        else if ((asc >= 'a') && (asc <= 'f'))
            bcd = (byte) (asc - 'a' + 10);
        else
            bcd = (byte) (asc - 48);
        return bcd;
    }

    //ASCII转BCD
    private static byte[] ASCII_To_BCD(byte[] ascii, int asc_len) {
        byte[] bcd = new byte[asc_len / 2];
        int j = 0;
        for (int i = 0; i < (asc_len + 1) / 2; i++) {
            bcd[i] = asc_to_bcd(ascii[j++]);
            bcd[i] = (byte) (((j >= asc_len) ? 0x00 : asc_to_bcd(ascii[j++])) + (bcd[i] << 4));
        }
        return bcd;
    }



    //字节转字符串
    public static String bcd2Str(byte[] bytes) {
        char temp[] = new char[bytes.length * 2], val;

        for (int i = 0; i < bytes.length; i++) {
            val = (char) (((bytes[i] & 0xf0) >> 4) & 0x0f);
            temp[i * 2] = (char) (val > 9 ? val + 'A' - 10 : val + '0');

            val = (char) (bytes[i] & 0x0f);
            temp[i * 2 + 1] = (char) (val > 9 ? val + 'A' - 10 : val + '0');
        }
        return new String(temp);
    }


    //BCD转整数
    public static int bcd2Int(byte[] code)
    {
        Integer dValue = -1;
        try{
            dValue =  Integer.parseInt(bcd2Str(code));
            return dValue;
        }
        catch (Exception ex)
        {

        }

        return dValue;
    }

    /**
     * 计算CRC16校验码
     *
     * @param bytes
     * @return
     */
    public static int getCRC(byte[] bytes,int nLen) {
        int CRC = 0x0000ffff;
        int POLYNOMIAL = 0x0000a001;

        if (bytes.length < nLen)
        {
            return 0;
        }

        int i, j;
        for (i = 0; i < nLen; i++) {
            CRC ^= ((int) bytes[i] & 0x000000ff);
            for (j = 0; j < 8; j++) {
                if ((CRC & 0x00000001) != 0) {
                    CRC >>= 1;
                    CRC ^= POLYNOMIAL;
                } else {
                    CRC >>= 1;
                }
            }
        }
        return CRC;
    }

    /**
     * 计算CRC16校验码
     *
     * @param dValue
     * @return
     */
    public static byte[] getBytes(double dValue) {

        long data = Double.doubleToLongBits(dValue);
        byte[] bytes = new byte[8];

        bytes[7] = (byte) (data & 0xff);

        bytes[6] = (byte) ((data >> 8) & 0xff);

        bytes[5] = (byte) ((data >> 16) & 0xff);

        bytes[4] = (byte) ((data >> 24) & 0xff);

        bytes[3] = (byte) ((data >> 32) & 0xff);

        bytes[2] = (byte) ((data >> 40) & 0xff);

        bytes[1] = (byte) ((data >> 48) & 0xff);

        bytes[0] = (byte) ((data >> 56) & 0xff);

        return bytes;
    }

    public static double bytesToDouble(byte[] bytes) {
        if (bytes.length != 8) {
            throw new IllegalArgumentException("字节数组长度必须为8");
        }

        long longBits = ((long) bytes[0] & 0xFF) << 56
                | ((long) bytes[1] & 0xFF) << 48
                | ((long) bytes[2] & 0xFF) << 40
                | ((long) bytes[3] & 0xFF) << 32
                | ((long) bytes[4] & 0xFF) << 24
                | ((long) bytes[5] & 0xFF) << 16
                | ((long) bytes[6] & 0xFF) << 8
                | ((long) bytes[7] & 0xFF);

        return Double.longBitsToDouble(longBits);
    }

    /**
     * 计算CRC16校验码
     *
     * @param fValue
     * @return
     */
    public static byte[] float2Bytes(float fValue) {

        int data = Float.floatToIntBits(fValue);
        byte[] bytes = new byte[4];

        int intBits = Float.floatToIntBits(fValue);
        int index = 0;
        bytes[index++] = (byte)(intBits&0xFF);
        bytes[index++] = (byte)((intBits>>8)&0xFF);
        bytes[index++] = (byte)((intBits>>16)&0xFF);
        bytes[index++] = (byte)((intBits>>24)&0xFF);

        return bytes;
    }

    public static String readFileByLines(String fileName) {

        BufferedReader reader = null;
        String sContent = "";
        String tempString = null;
        try {
            File file = new File(fileName);

            if (!file.exists()){
                return sContent;
            }

            //System.out.println("以行为单位读取文件内容，一次读一整行：");
            InputStreamReader inputStreamReader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
            reader = new BufferedReader(inputStreamReader);

            int line = 1;
            // 一次读入一行，直到读入null为文件结束
            while ((tempString = reader.readLine()) != null) {
                // 显示行号
                //  System.out.println("line " + line + ": " + tempString);
                line++;

                if (null != tempString){
                    sContent  = sContent+tempString+"\n";
                }

            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e1) {
                }
            }
        }

        return sContent;
    }

    public static List<String> readFileLinesList(String fileName) {

        BufferedReader reader = null;
        String sContent = "";
        String tempString = null;
        List<String> lst = new ArrayList<String>();
        try {


             File file = new File(fileName);

            if (!file.exists()){
                return lst;
            }

            //System.out.println("以行为单位读取文件内容，一次读一整行：");
            InputStreamReader inputStreamReader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
            reader = new BufferedReader(inputStreamReader);

            int line = 1;
            // 一次读入一行，直到读入null为文件结束
            while ((tempString = reader.readLine()) != null) {
                // 显示行号
                //  System.out.println("line " + line + ": " + tempString);
                line++;

                if (null != tempString){
                    lst.add(tempString);

                }

            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e1) {
                }
            }
        }

        return lst;
    }

    /*
           @ 函数名称:   writeFile
           @ 说明:      将数据写入文件
           @ 参数:      1、fileName，文件名称,含路径
                       2、sContent，内容
           @ 返回值:    true:成功,false:失败
           @ 作者:      zxr
           @ 日期:      2024-6-11
        */
    public static boolean writeFile(String fileName,byte[] byteCotent) {

        FileOutputStream outputStream = null;

        try {
            File file = new File(fileName);
            if (file.exists()){           //存在则先删除，然后再创建新的
                file.delete();
            }

            if (!file.createNewFile()){
                return false;
            }

            outputStream = new FileOutputStream(file);
            outputStream.write(byteCotent);

            return true;

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException e1) {
                }
            }
        }

        return false;
    }

    /*
       @ 函数名称:   readFile
       @ 说明:      从文件中读取二进制数据流
       @ 参数:      1、fileName，文件名称,含路径
       @ 返回值:    true:成功,false:失败
       @ 作者:      zxr
       @ 日期:      2024-6-11
    */
    public static byte[] readFile(String fileName) {

        byte[] data = null;

        try{

            File file = new File(fileName);
            long nFileLen =  file.length();

            // 判断文件是否存在以及是否是一个文件
            if (file.exists() && file.isFile()) {
                // 获取文件长度
                nFileLen = file.length();
                if (nFileLen > 20000000)     //大于50M的文件不能装载
                {
                    return null;
                }
            }
            else {
                return null;
            }

            data = new byte[(int)nFileLen];


            FileInputStream fileInputStream = new FileInputStream(file);
            BufferedInputStream bufferedInputStream = new BufferedInputStream(fileInputStream);

            byte[] buffer = new byte[20000000];
            int index = 0;
            int bytesRead;
            while ((bytesRead = bufferedInputStream.read(buffer)) != -1) {
                // 处理读取到的字节数据
                // 比如打印字节内容：
                data = Arrays.copyOfRange(buffer, 0, bytesRead);

            }
            bufferedInputStream.close();
            fileInputStream.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }

        return data;
    }

    /*
      @ 函数名称:   generateFileNameQXZ
      @ 说明:      获取气象预报文件名称
      @ 参数:      1、path，文件名称,含路径
                  2、stationCode，子站名称
      @ 返回值:    true:成功,false:失败
      @ 作者:      zxr
      @ 日期:      2024-6-11
   */
    public static   String generateFileNameQXZ(String stationCode) {
        ZonedDateTime currentTime = ZonedDateTime.now(ZoneId.systemDefault());
        DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");
        return  String.format("%s_CFT_%s_%s",
                stationCode,
                "QXZ",
                currentTime.format(FILE_NAME_TIME_FORMATTER)) + ".WPD";
    }

    /*
     @ 函数名称:   generateFileNameQXZ
     @ 说明:      获取气象预报文件名称
     @ 参数:      1、path，文件名称,含路径
                 2、stationCode，子站名称
     @ 返回值:    true:成功,false:失败
     @ 作者:      zxr
     @ 日期:      2024-6-11
    */
    public  static   String generateFileNameNPW(String stationCode) {
        ZonedDateTime currentTime = ZonedDateTime.now(ZoneId.systemDefault());
        DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
        return  String.format("%s_CFT_%s_%s",
                stationCode,
                "NPW",
                currentTime.format(FILE_NAME_TIME_FORMATTER)) + ".WPD";
    }

    /*
     @ 函数名称:   generateFileNameCQD
     @ 说明:      获取超短期文件名称
     @ 参数:      1、path，文件名称,含路径
                 2、stationCode，子站名称
     @ 返回值:    true:成功,false:失败
     @ 作者:      zxr
     @ 日期:      2024-6-11
  */
    public static    String generateFileNameCQD(String stationCode) {
        ZonedDateTime currentTime = ZonedDateTime.now(ZoneId.systemDefault());
        DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");
        return  String.format("%s_%s_%s",
                stationCode,
                "CQD",
                currentTime.format(FILE_NAME_TIME_FORMATTER)) + ".WPD";
    }
    /*
         @ 函数名称:   generateFileNameQD
         @ 说明:      获取超短期文件名称
         @ 参数:      1、path，文件名称,含路径
                     2、stationCode，子站名称
         @ 返回值:    true:成功,false:失败
         @ 作者:      zxr
         @ 日期:      2024-6-11
      */
    public  static   String generateFileNameQD(String stationCode) {
        ZonedDateTime currentTime = ZonedDateTime.now(ZoneId.systemDefault());
        DateTimeFormatter FILE_NAME_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm");
        return  String.format("%s_%s_%s",
                stationCode,
                "QD",
                currentTime.format(FILE_NAME_TIME_FORMATTER)) + ".WPD";
    }

    public static List<InetAddress> getLocalIPAddresses() {
        List<InetAddress> localIPs = new ArrayList<>();
        try {
            // 遍历所有网络接口
            for (NetworkInterface iface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                // 遍历接口的所有IP地址
                for (InetAddress addr : Collections.list(iface.getInetAddresses())) {
                    localIPs.add(addr);
                }
            }
        } catch (SocketException e) {
            e.printStackTrace();
        }
        return localIPs;
    }

    // 检查指定IP是否为本机地址
    public static boolean isLocalIP(String ip) {
        try {
            // 解析待检查的IP
            InetAddress target = InetAddress.getByName(ip);

            // 检查是否是环回地址（如127.0.0.1）
            if (target.isLoopbackAddress()) {
                return true;
            }

            // 检查是否在本机IP列表中
            for (InetAddress localIP : getLocalIPAddresses()) {
                if (localIP.equals(target)) {
                    return true;
                }
            }
        } catch (UnknownHostException e) {
            System.err.println("无效的IP地址: " + ip);
        }
        return false;
    }
}
