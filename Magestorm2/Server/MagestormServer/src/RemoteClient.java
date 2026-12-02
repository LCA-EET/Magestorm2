import java.math.BigInteger;
import java.net.DatagramPacket;
import java.net.InetAddress;

public class RemoteClient extends RemoteTerminal{
    private String _username;
    private boolean _subscribedToMatches;
    private BigInteger _matchPassword;

    public RemoteClient(UDPTransmission received){
        _subscribedToMatches = false;
        _hostAddress = received.OriginAddress();
        _port = received.OriginPort();
        SetDurationRemaining(ServerParams.PregameInactivity);
    }

    public void SetMatchPassword(BigInteger matchPasswordHash){
        _matchPassword = matchPasswordHash;
    }
    public BigInteger GetMatchPassword(){
        return _matchPassword;
    }
    public void SetNameAndID(String username, int ID){
        _objectID = ID;
        _username = username;
    }

    public void MarkInGame(){
        SetDurationRemaining(0);
    }

    public void SubscribeToMatches(){
        _subscribedToMatches = true;
    }
    public void UnsubscribeFromMatches(){
        _subscribedToMatches = false;
    }
    public boolean IsSubscribedToMatches(){
        return _subscribedToMatches;
    }

    public String GetUserName(){
        return _username;
    }

    @Override
    public String toString(){
        return "Client ID: " + _objectID + ", " + _hostAddress.toString() + ":" + _port + " " + _username;
    }
}
