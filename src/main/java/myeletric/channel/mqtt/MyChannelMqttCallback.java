package myeletric.channel.mqtt;

import myeletric.log.MyLog;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public class MyChannelMqttCallback implements MqttCallbackExtended {

    private MyMqttChannel channel = null;

    public MyChannelMqttCallback(MyMqttChannel channelTmp)
    {
        channel = channelTmp;
    }

    @Override
    public void connectionLost(Throwable cause) {

        if (null != channel)
        {
            channel.OnDisconnected();
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {

        if (null != channel)
        {
            MqttMsg msg = new MqttMsg(topic,message.getPayload());
            channel.OnReceived(msg);
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {

        int kkk = 0;

    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {

        if (null != channel)
        {
            if (reconnect){

                channel.OnReconnected();
                MyLog.getSinTon().log("Mqtt ReConnected"+serverURI+"\n");

            }
            else{
                channel.OnConnected();
                MyLog.getSinTon().log("Mqtt connected111:"+serverURI+"\n");

            }

        }
    }
}
