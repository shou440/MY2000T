package myeletric.manage.mqtt;

import myeletric.channel.mqtt.MqttMsg;
import myeletric.channel.mqtt.MyMqttChannel;
import myeletric.log.MyLog;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public class MyMqttStubCallback implements MqttCallbackExtended {

    private MyMqttStub mqttStub = null;

    public MyMqttStubCallback(MyMqttStub stub)
    {
        mqttStub = stub;
    }

    @Override
    public void connectionLost(Throwable cause) {

        if (null != mqttStub)
        {
            mqttStub.OnDisconnected();
        }
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {

        if (null != mqttStub)
        {
            try {
                MqttMsg msg = new MqttMsg(topic,message.getPayload());
                mqttStub.OnReceived(msg);
            }
            catch (Exception ex){

            }

        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {

        int kkk = 0;

    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {

        if (null != mqttStub)
        {
            if (reconnect){

                mqttStub.OnReconnected();
                MyLog.getSinTon().log("Mqtt ReConnected"+serverURI+"\n");

            }
            else{
                mqttStub.OnConnected();
                MyLog.getSinTon().log("Mqtt connected:"+serverURI+"\n");

            }

        }
    }
}
