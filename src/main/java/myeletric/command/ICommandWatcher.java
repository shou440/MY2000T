package myeletric.command;

public interface ICommandWatcher {
    public void onCmdMsg(MyCommand cmd, Integer nState, String sMsg);
}
