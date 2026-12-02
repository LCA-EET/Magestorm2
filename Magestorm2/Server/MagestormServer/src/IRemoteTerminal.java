import java.net.InetAddress;

public interface IRemoteTerminal {
    InetAddress GetHostAddress();
    int GetHostPort();
}
