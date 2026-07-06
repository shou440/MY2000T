package myeletric.debug;


public class CodePakage {

    public Integer device_no;
    public String  timestr;
    public String  devicename;
    public String  hexcode;
    public Integer sendflag;

    public CodePakage(Integer gather_no, String timestr, String devicename, String hexcode, Integer sendflag) {
        this.device_no = gather_no;
        this.timestr = timestr;
        this.devicename = devicename;
        this.hexcode = hexcode;
        this.sendflag = sendflag;

    }
}
