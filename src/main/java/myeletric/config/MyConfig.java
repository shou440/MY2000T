package myeletric.config;

import com.alibaba.fastjson.JSONObject;
import myeletric.common.utils.CommonFun;

public class MyConfig {

    private String BaseFilePath;
    private String timeFlag;
    private  Integer cap;
    private Integer tilt;
    private Integer azimuth;
    private Double efficiency;
    private Double diffuse;
    private Integer modelNo;
    private String version;
    private Integer isdeploy;
    private Integer isdefault;
    private Integer delflag;
    private String timeStr;
    private String API_BASE_URL;
    private String solarKey;
    private String weathKey;
    private String ywd;
    private String station_name;

    private Integer deviceNo;
    private Integer CDQ_H;
    private Integer CDQ_P;
    private Integer DQ_H;
    private Integer DQ_P;
    //获取中期的历史值及预测值
    private Integer ZQ_H;
    private Integer ZQ_P;

    private String station_code;
    private String station_file_path;

    private String region = "";

    private boolean is_abort = false;

    private boolean has_loaded = false;


    private static MyConfig singleton = null;

    //获取单件对象
    public static MyConfig getSingleton(){

        if(singleton == null){
            singleton = new MyConfig();
        }

        return singleton;
    }

    public boolean hasLoad(){
        return has_loaded;
    }

    //从当前的配置文件中读取光功率系统配置
    public boolean load(){

        String sConfig = "";
        try{
            sConfig = CommonFun.readFileByLines("model.json");

            if (sConfig == null || sConfig.length() == 0){
                return false;
            }

            JSONObject jsonObject = JSONObject.parseObject(sConfig);
            BaseFilePath = jsonObject.getString("BaseFilePath");
            timeFlag = jsonObject.getString("timeFlag");
            cap = jsonObject.getInteger("cap");
            tilt = jsonObject.getInteger("tilt");
            azimuth = jsonObject.getInteger("azimuth");
            efficiency = jsonObject.getDouble("efficiency");
            diffuse = jsonObject.getDouble("diffuse");
            modelNo = jsonObject.getInteger("modelNo");
            version = jsonObject.getString("version");
            isdeploy = jsonObject.getInteger("isdeploy");
            isdefault = jsonObject.getInteger("isdefault");
            delflag = jsonObject.getInteger("delflag");
            timeStr = jsonObject.getString("timeStr");
            API_BASE_URL = jsonObject.getString("API_BASE_URL");
            solarKey = jsonObject.getString("solarKey");
            weathKey = jsonObject.getString("weathKey");
            ywd = jsonObject.getString("ywd");
            station_name = jsonObject.getString("station_name");
            deviceNo = jsonObject.getInteger("deviceNo");
            CDQ_H = jsonObject.getInteger("CDQ_H");
            CDQ_P = jsonObject.getInteger("CDQ_P");
            DQ_H = jsonObject.getInteger("DQ_H");
            DQ_P = jsonObject.getInteger("DQ_P");
            ZQ_H = jsonObject.getInteger("ZQ_H");
            ZQ_P = jsonObject.getInteger("ZQ_P");
            station_code = jsonObject.getString("station_code");
            station_file_path = jsonObject.getString("station_file_path");
            region = jsonObject.getString("region");

            has_loaded = true;

        }
        catch (Exception ex){
            is_abort = true;
            return false;
        }

        return true;
    }

}
