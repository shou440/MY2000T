package myeletric.manage;

import myeletric.common.utils.CommonFun;
import myeletric.device.MyYC;
import myeletric.device.MyYCContainer;
import myeletric.log.MyHexCode;
import myeletric.log.MyLog;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;

public class ManageStub {

    //命令状态
    public static final int  MANAGE_CMD_READ_FILEINFO = 0x01;            //读取文件信息
    public static final int  MANAGE_CMD_TRANS_FILE    = 0x02;            //传输文件
    public static final int  MANAGE_CMD_READ_YX = 0x03;                 //读取遥信配置文件
    public static final int  MANAGE_CMD_READ_YC = 0x04;                 //读取遥测配置文件
    public static final int  MANAGE_CMD_READ_YK = 0x05;                 //读取遥控配置文件
    public static final int  MANAGE_CMD_DEBUG = 0x06;                   //调试通道报文
    public static final int  MANAGE_CMD_DEBUGCODE= 0x07;                   //调试通道报文



    //命令执行结果
    public static final int  CMD_SUCCESS = 0x00;                        //错误代码:成功
    public static final int  CMD_READFILE_FALIED = 0x01;                //错误代码:读取文件失败

    public static final int  SEND_PAKAGE_LEN        = 2000;              //每次发送数据包的长度

    /************************************************************************************************************************************************************
     *                                                      变量定义
     * 1、working，工作标记
     * 2、sinTon，单件对象
     * 3、thread_rec，读取线程
     * 4、thread_send,发送线程
     * 3、thread_work，工作线程
     * 4、server_socket，服务器句柄
     * 5、buffer，数据接收缓冲
     * 6、queue_rec，数据接收队列
     * 7、link_state，链路状态
     * 8、m_isLinkReset，网络连接重置标志
     * 9、is_receiving_file，是否正在接收文件
     * 10、cur_filename，当前文件名称
     *************************************************************************************************************************************************************/
    public boolean working = true;
    public static ManageStub sinTon = null;
    public ManageRecThread thread_rec = null;
    public ManageSendThread thread_send = null;
    public ManageWorkThread thread_work = null;
    public ManageListenThread thread_listen = null;
    private ServerSocket server_socket = null;
    private Socket client_socket = null;
    private boolean has_connected = false;
    private int buffer_size = 0;
    private byte[] input_bytes = new byte[10240];
    private byte[] buffer_bytes = new byte[10240];
    private byte[] output_bytes = new byte[10240];
    private DataInputStream input_stream = null;
    private DataOutputStream output_stream = null;
    protected LinkedBlockingQueue<byte[]> queue_rec = new LinkedBlockingQueue<byte[]>();
    protected LinkedBlockingQueue<byte[]> queue_send = new LinkedBlockingQueue<byte[]>();

    protected boolean is_receiving_file = false;
    protected String  file_name = "";
    protected byte[]  file_buffer = null;
    protected int     has_rec_len = 0;
    protected int     file_len = 0;
    protected int     last_recfile_tick = 0;


    /*
     @ 函数名称:   ManageStub
     @ 说明:      获取维护接口的单件对象
     @ 参数:      无
     @ 返回值:    维护通道
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public static ManageStub ManageStub() {
        if (sinTon == null) {
            sinTon = new ManageStub();
        }
        return sinTon;
    }


    /*
    @ 函数名称:   start
    @ 说明:      启动维护接口
    @ 参数:      无
    @ 返回值:    true:启动成功，false:启动失败
    @ 作者:      zxr
    @ 日期:      2026-3-26
  */
    public boolean start() {

        openService();

        working = true;

        //启动接收线程
        thread_rec = new ManageRecThread(this);
        thread_rec.start();

        //启动数据发送线程
        thread_send = new ManageSendThread(this);
        thread_send.start();

        //启动工作线程
        thread_work = new ManageWorkThread(this);
        thread_work.start();

        thread_listen = new ManageListenThread(this);
        thread_listen.start();


        return true;
    }


    /*
     @ 函数名称:   openService
     @ 说明:      打开服务
     @ 参数:      无
     @ 返回值:    true:启动成功，false:启动失败
     @ 作者:      zxr
     @ 日期:      2026-3-26
    */
    public boolean openService() {

        try {
            server_socket = new ServerSocket(5008);
        } catch (Exception ex) {

        }
        return false;
    }

    /*
    @ 函数名称:   ManageStub
    @ 说明:      获取维护接口的单件对象
    @ 参数:      无
    @ 返回值:    维护通道
    @ 作者:      zxr
    @ 日期:      2026-3-26
  */
    public void listen() {

        while (working) {

            try {

                Thread.sleep(10);

                Socket socket = server_socket.accept();
                if (null != socket) {

                    if (null != client_socket) {

                        //关闭输入流
                        try {
                            client_socket.getInputStream().close();
                        } catch (Exception ex) {

                        }
                        //关闭输出流
                        try {
                            client_socket.getOutputStream().close();
                        } catch (Exception ex) {

                        }

                        //关闭句柄
                        try {
                            client_socket.close();
                        } catch (Exception ex) {

                        }
                    }

                    client_socket = socket;
                    input_stream = new DataInputStream(client_socket.getInputStream());
                    output_stream = new DataOutputStream(client_socket.getOutputStream());

                }
            } catch (Exception ex) {

            }
        }
    }


    /*
     @ 函数名称:   readFunc
     @ 说明:      获取维护接口的单件对象
     @ 参数:      无
     @ 返回值:    维护通道
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void readFunc() {

        while (working) {

            try {

                Thread.sleep(10);

                if (null != client_socket && client_socket.isConnected()) {

                    int nLen = input_stream.read(input_bytes);
                    if (nLen > 0) {

                        byte[] rec = Arrays.copyOf(input_bytes, nLen);

                        //和原来的报文进行拼接
                        if (buffer_size + rec.length <= buffer_bytes.length) {
                            for (int i = 0; i < rec.length; i++) {
                                buffer_bytes[buffer_size++] = rec[i];
                            }
                        }

                        //提取整包的数据
                        int startIndex = 0;
                        int index = 0;
                        for (int i = 0; i < buffer_size - 5; i++) {
                            if (buffer_bytes[i] == 0x68 && buffer_bytes[i + 3] == 0x68) {
                                int nFrameLen = buffer_bytes[i + 1];       //提取长度
                                nFrameLen <<= 8;
                                nFrameLen += buffer_bytes[i + 2];

                                int sum = 0;
                                if (nFrameLen <= buffer_size - 5 && buffer_bytes[i + nFrameLen + 5] == 0x16) {           //计算校验码是否整齐

                                    byte[] frame = Arrays.copyOfRange(buffer_bytes, i, nFrameLen + 6);
                                    queue_rec.put(frame);

                                    if (nFrameLen + 5 + i < buffer_size) {

                                        byte[] left = Arrays.copyOfRange(buffer_bytes, nFrameLen + 6 + i, buffer_size);    //取剩下的数据帧
                                        Arrays.fill(buffer_bytes, (byte) 0x00);                                            //将原来清零
                                        System.arraycopy(left, 0, buffer_bytes, 0, left.length);              //然后将剩余帧放进数据
                                        buffer_size = left.length;
                                    } else {
                                        Arrays.fill(buffer_bytes, (byte) 0x00);
                                        buffer_size = 0;
                                    }
                                }
                            }
                        }

                    }
                }
            } catch (Exception ex) {

            }
        }
    }

    /*
    @ 函数名称:   ManageStub
    @ 说明:      获取维护接口的单件对象
    @ 参数:      无
    @ 返回值:    维护通道
    @ 作者:      zxr
    @ 日期:      2026-3-26
    */
    public void sendFunc() {

        while (working) {

            try {

                Thread.sleep(10);

                if (null != client_socket && client_socket.isConnected() && queue_send.size() > 0) {

                    byte[] sendData = queue_send.poll();
                    if (null != sendData) {
                        output_stream.write(sendData);
                    }

                }

            } catch (Exception ex) {

            }
        }
    }

    /*
      @ 函数名称:   ManageStub
      @ 说明:      获取维护接口的单件对象
      @ 参数:      无
      @ 返回值:    维护通道
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void workFunc() {

        while (working) {

            try {

                Thread.sleep(10);

                //拼装接收到的数据
                byte[] rec = null;
                if (queue_rec.size() > 0) {
                    rec = queue_rec.poll();
                }

                if (null == rec) {
                    continue;
                }

                //根据接收到的命令做不同的处理
                proccessRec(rec);

                //判断当前是否在接收缓冲文件
                if (is_receiving_file){
                    int nGap = CommonFun.GetGap(last_recfile_tick);
                    if (nGap > 10) {
                        resetRecFile();
                    }
                }

            } catch (Exception ex) {

            }
        }
    }


    /*
    @ 函数名称:   sendDebug
    @ 说明:      发送报文调试给主机
    @ 参数:      1、code，调试报文
    @ 返回值:    无
    @ 作者:      zxr
    @ 日期:      2026-3-26
  */
    public void sendMqttDebug(MyHexCode debugCode) {

    }

    /*
     @ 函数名称:   sendDebug
     @ 说明:      发送报文调试给主机
     @ 参数:      1、code，调试报文
     @ 返回值:    无
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void sendTcpDebug(MyHexCode debugCode) {

        if (null == debugCode || debugCode.code == null || debugCode.code.length == 0){
            return;
        }

        int nLen = debugCode.code.length;
        if (nLen <= 0){
            return;
        }

        //数据类型1+2字节报文长度
        int index = 0;
        byte[] asdu =  new byte[nLen+12];

        //1命令+2个通道号+2个网关号+1发送标志+4时间Tick+2报文长度+1报文
        asdu[index++] = (byte) MANAGE_CMD_DEBUGCODE;

        asdu[index++] = (byte) ((debugCode.channel_no>>8)&0xFF);
        asdu[index++] = (byte) (debugCode.channel_no&0xFF);

        asdu[index++] = (byte) ((debugCode.gather_no>>8)&0xFF);
        asdu[index++] = (byte) (debugCode.gather_no&0xFF);

        asdu[index++] = (byte) (debugCode.send_flag&0xFF);

        asdu[index++] = (byte) ((debugCode.send_tick>>24)&0xFF);
        asdu[index++] = (byte) ((debugCode.send_tick>>16)&0xFF);
        asdu[index++] = (byte) ((debugCode.send_tick>>8)&0xFF);
        asdu[index++] = (byte) (debugCode.gather_no&0xFF);

        asdu[index++] = (byte) ((nLen>>8)&0xFF);
        asdu[index++] = (byte) (nLen&0xFF);

        //将Json字节数据拷贝到asdu中
        System.arraycopy(debugCode.code, 0, asdu, index, debugCode.code.length);

        sendASDU(asdu);

    }

    /*
     @ 函数名称:   sendData
     @ 说明:      发送数据
     @ 参数:      1、data，字节数据
     @ 返回值:    维护通道
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public boolean sendASDU(byte[] asdu) {

        try{
            if(!client_socket.isConnected() || asdu == null){
                return false;
            }

            byte[] data = new byte[asdu.length+6];
            int index = 0;
            int nLen = asdu.length;
            int sum = 0;

            data[index++] = (byte)0x68;
            data[index++] = (byte)((nLen>>8)&0xFF);
            data[index++] = (byte)((nLen)&0xFF);;
            data[index++] = (byte)0x68;

            for(int i = 0; i < asdu.length; i++){
                data[index++] = (byte)asdu[i];
                sum += asdu[i];
            }

            data[index++] = (byte)(sum&0xFF);
            data[index++] = 0x16;


            output_stream.write(data);
            output_stream.flush();
        }
        catch (Exception ex){

            return false;
        }
        return true;
    }

    /*
       @ 函数名称:   ackError
       @ 说明:      响应错误
       @ 参数:      1、data，字节数据
       @ 返回值:    维护通道
       @ 作者:      zxr
       @ 日期:      2026-3-26
    */
    public void ackError(int nCmd,int nErrCode) {

        byte[] asdu = new byte[2];
        asdu[0] = (byte)nCmd;
        asdu[1] = (byte)nErrCode;
        sendASDU(asdu);
    }

    /*
     @ 函数名称:   sendFileData
     @ 说明:      发送文件数据块，采用分帧发送
     @ 参数:      1、data，字节数据
     @ 返回值:    维护通道
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void sendFileData(byte[] byteFile,byte[] byteFileName) {


        //4个帧头，1个命令，32个字节文件名称,1个校验码，1个结束符
        if (byteFile == null || byteFile.length == 0){
            return;
        }

        int nPakageLen = SEND_PAKAGE_LEN;
        int nPakageCount = byteFile.length / SEND_PAKAGE_LEN;
        int nLeft = 0;
        int index = 0;
        if (nPakageCount*SEND_PAKAGE_LEN  < byteFile.length){
            nPakageCount = nPakageCount+1;
        }


        int nFileLen = byteFile.length;
        for (int i = 0; i < nPakageCount; i++) {

            nLeft = byteFile.length - i * nPakageLen;      //计算数据包的长度
            if (nLeft > SEND_PAKAGE_LEN) {
                nPakageLen = SEND_PAKAGE_LEN;
            }
            else{
                nPakageLen = nLeft;
            }

            //1个命令+1个错误代码+32文件名称+4字节文件长度+2个包索引+数据
            byte[] asdu = new byte[nPakageLen+40];
            index = 0;

            asdu[index++] = (byte)MANAGE_CMD_READ_FILEINFO;    //命令域
            asdu[index++] = (byte)CMD_SUCCESS;                 //执行结果

            //文件名称
            for (int j = 0; j < byteFileName.length&& j < 32; j++) {
                asdu[index++] = (byte)byteFileName[j];
            }
            index = 34;

            //文件长度
            asdu[index++] = (byte)((nFileLen>>24)&0xFF);
            asdu[index++] = (byte)((nFileLen>>16)&0xFF);
            asdu[index++] = (byte)((nFileLen>>8)&0xFF);
            asdu[index++] = (byte)((nFileLen)&0xFF);


            asdu[index++] = (byte)((i>>8)&0xFF);                 //执行结果
            asdu[index++] = (byte)((i)&0xFF);                 //执行结果


            System.arraycopy(byteFile, i*SEND_PAKAGE_LEN, asdu, index, nPakageLen);

            byte[] bytPakage = new byte[nPakageLen];
            System.arraycopy(byteFile, i*SEND_PAKAGE_LEN, bytPakage, 0, nPakageLen);
            String sContent = new String(bytPakage);
            byte dataLast = asdu[asdu.length-1];

            sendASDU(asdu);

        }

    }

    /*
      @ 函数名称:   proccessReadChannel
      @ 说明:      读取通道配置数据
      @ 参数:      无
      @ 返回值:    维护通道
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void proccessReadFile(byte[] rec) {


        //4个帧头，1个命令，32个字节文件名称,1个校验码，1个结束符
        if (rec.length != 45){
            return;
        }

        byte[] bytFileName = Arrays.copyOfRange(rec, 5, 32);
        int index = 0;
        for(int i =0; i < 32; i++){
            if (bytFileName[i] != (byte) 0x00){
                index++;
            }else{
                i = 33;
            }
        }
        byte[] fileName = Arrays.copyOfRange(bytFileName, 0, index);
        String sFileName = new String(fileName);
        byte[] fileData = CommonFun.readFile(sFileName);

        String sContent = new String(fileData);
        byte bytValue = fileData[fileData.length-1];
        if (fileData == null || fileData.length == 0){

            MyLog.getSinTon().log("读取文件"+sFileName+"失败\n");
            ackError(MANAGE_CMD_READ_FILEINFO,CMD_READFILE_FALIED);
            return;
        }

        byte[] data = fileData;

        //分帧传送文件数据(一帧长度不超过2K)
        sendFileData(data,bytFileName);
    }

    /*
         @ 函数名称:   proccessWriteFile
         @ 说明:      写入文件
         @ 参数:      无
         @ 返回值:    维护通道
         @ 作者:      zxr
         @ 日期:      2026-3-26
       */
    public void resetRecFile() {

        file_buffer = null;
        is_receiving_file = false;
        file_len = 0;
        has_rec_len= 0;
        file_name = "";
    }


    /*
      @ 函数名称:   proccessWriteFile
      @ 说明:      写入文件
      @ 参数:      无
      @ 返回值:    维护通道
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void proccessWriteFile(byte[] rec) {


        //4个帧头，1个命令，32个字节文件名称,4个文件长度、2个文件块索引、1个校验码，1个结束符
        if (rec.length < 45){
            resetRecFile();
            return;
        }

        //提取文件名称
        byte[] fileName = Arrays.copyOfRange(rec, 5, 32);
        String sFileName = new String(fileName);

        int nFrameLen = rec[1];
        nFrameLen <<= 8;
        nFrameLen += rec[2];

        //判断数据长度是否正确
        if (nFrameLen+45 != rec.length ){
            resetRecFile();
            return;
        }

        //提取文件长度
        int index = 37;
        int nFileLen = rec[index++];
        nFileLen <<= 8;
        nFileLen += rec[index++];
        nFileLen <<= 8;
        nFileLen += rec[index++];
        nFileLen <<= 8;
        nFileLen += rec[index++];

        //包索引
        int nPakageIndex = rec[index++];
        nPakageIndex <<= 8;
        nPakageIndex += rec[index++];

        //如果收到新的文件块，则根据文件长度写一个空的文件
        if (!is_receiving_file){

            file_buffer = new byte[nFileLen];
            is_receiving_file = true;
            file_len = nFileLen;
            has_rec_len= 0;
            file_name = sFileName;
        }
        else{
            if (sFileName.equals(file_name) || nFileLen != file_len){      //查看文件名称是否正确
                resetRecFile();
                return;
            }
        }

        //缓存文件:计算该包在文件中的位置
        int nFileIndex = nPakageIndex*SEND_PAKAGE_LEN;

        //判断总的文件长度是否超长了
        if (nFileIndex+nFrameLen > nFileLen){
            resetRecFile();
            return;
        }

        //缓存文件
        for(int i = 0; i < nFrameLen; i++){
            buffer_bytes[nFileIndex+i] = rec[43+i];
        }


        //判断文件是否缓存完成
        has_rec_len += nFrameLen;
        if (has_rec_len >= nFileLen){
            CommonFun.writeFile(sFileName, file_buffer);
            resetRecFile();
        }

        last_recfile_tick = CommonFun.GetTick();


    }

    /*
     @ 函数名称:   proccessReadYC
     @ 说明:      处理读取遥测的命令
     @ 参数:      无
     @ 返回值:    维护通道
     @ 作者:      zxr
     @ 日期:      2026-3-26
   */
    public void proccessReadYC() {


        //4个帧头，1个命令，1个结果，n个遥测数,12n个遥测数据(2个字节设备号+2字节遥测号+4字节浮点数+4字节刷新时间),1个校验码，1个结束符
        List<MyYC> lstYC = MyYCContainer.getSinTon().getAll();
        Collections.sort(lstYC);


        //每20个遥测一帧数据
        int nTotal = lstYC.size();
        int nYCFrameCount = 300;
        int nFrames = nTotal/nYCFrameCount+1;
        int nYCCount = nYCFrameCount;

        for(int i = 0; i < nFrames; i++){

            int nLeft = nTotal - i*nYCFrameCount;

            if (nLeft <= 0){      //发送完了退出
                return;
            }

            if (nLeft > nYCFrameCount){
                nYCCount = nYCFrameCount;
            }
            else{
                nYCCount = nLeft;
            }

            //1字节命令+1字节结果+2字节遥测总数+1字节的遥测个数+遥测数据块（每个12个字节，设备2+遥测号2+4字节浮点值+4字节采样时间）
            byte[] asdu = new byte[5+12*nYCCount];
            int index = 0;

            asdu[index++] = MANAGE_CMD_READ_YC;
            asdu[index++] = CMD_SUCCESS;
            asdu[index++] = (byte)((nTotal>>8)&0xFF);
            asdu[index++] = (byte)((nTotal)&0xFF);
            asdu[index++] = (byte)((nYCCount)&0xFF);

            for(int j = 0; j < nYCCount; j++){

                MyYC yc = lstYC.get(j+i*nYCCount);
                if(null != yc){

                    asdu[index++] =  (byte)((yc.device_no>>8)&0xFF);    //设备号
                    asdu[index++] =  (byte)((yc.device_no)&0xFF);

                    asdu[index++] =  (byte)((yc.yc_no>>8)&0xFF);       //遥测号
                    asdu[index++] =  (byte)((yc.yc_no)&0xFF);

                    byte[] byteValue = CommonFun.float2Bytes((float)yc.getValue());   //浮点数
                    asdu[index++] =  byteValue[0];
                    asdu[index++] =  byteValue[1];
                    asdu[index++] =  byteValue[2];
                    asdu[index++] =  byteValue[3];

                    asdu[index++] =  (byte)((yc.fresh_tick>>24)&0xFF);
                    asdu[index++] =  (byte)((yc.fresh_tick>>16)&0xFF);
                    asdu[index++] =  (byte)((yc.fresh_tick>>8)&0xFF);
                    asdu[index++] =  (byte)((yc.fresh_tick)&0xFF);

                }
                else{
                    for(int k = 0; k < 12; k++){
                        asdu[index++] = 0x00;
                    }
                }
            }

            sendASDU(asdu);
        }

    }

    /*
      @ 函数名称:   proccessDebug
      @ 说明:      打开或者关闭调试
      @ 参数:      报文
      @ 返回值:    无
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void proccessDebug(byte[] rec)
    {
        if (null == rec || rec.length != 11 || rec[4] != MANAGE_CMD_DEBUG){
            return;
        }

        //提取通道号和gather号，0则为关闭
        int nChannelNO = rec[5];
        nChannelNO <<= 8;
        nChannelNO += rec[6];

        MyLog.getSinTon().setDebug(nChannelNO);

        //回复主站
        byte[] asdu = new byte[6];
        int index = 0;
        asdu[index++] = MANAGE_CMD_DEBUG;
        asdu[index++] = CMD_SUCCESS;
        asdu[index++] = (byte)((nChannelNO>>8)&0xFF);
        asdu[index++] = (byte)((nChannelNO)&0xFF);
        asdu[index++] = (byte)0x00;
        asdu[index++] = (byte)0x00;



        try{

        }
        catch (Exception ex){

        }

        sendASDU(asdu);
    }

    /*
      @ 函数名称:   ManageStub
      @ 说明:      获取维护接口的单件对象
      @ 参数:      无
      @ 返回值:    维护通道
      @ 作者:      zxr
      @ 日期:      2026-3-26
    */
    public void proccessRec(byte[] rec) {

        if (null == rec){
            return;
        }

        int index = 4;

        //提取命令
        int nCmd = rec[index++];
        switch (nCmd) {
            case MANAGE_CMD_READ_FILEINFO:          //读取文件信息
            {
                proccessReadFile(rec);
                break;
            }
            case MANAGE_CMD_TRANS_FILE:            //上传文件到通讯管理机
            {
                proccessWriteFile(rec);
                break;
            }
            case MANAGE_CMD_READ_YX:               //读取遥信值
            {
                proccessWriteFile(rec);
                break;
            }
            case MANAGE_CMD_READ_YC:               //读取遥测值
            {
                proccessReadYC();
                break;
            }
            case MANAGE_CMD_DEBUG:{               //调试报文的通道启停
                proccessDebug(rec);
                break;
            }
        }


    }
}