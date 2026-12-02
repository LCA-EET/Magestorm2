import java.net.InetAddress;

public class RemoteTerminal extends TimedObject {
    protected InetAddress _hostAddress;
    protected int _port;

    public RemoteTerminal(){

    }

    public RemoteTerminal(InetAddress host, int port){
        _hostAddress = host;
        _port = port;
    }

    public InetAddress GetHostAddress(){
        return _hostAddress;
    }

    public int GetPort(){
        return _port;
    }
}
