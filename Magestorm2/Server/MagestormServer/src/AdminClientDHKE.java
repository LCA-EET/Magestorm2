import java.net.InetAddress;

public class AdminClientDHKE extends UDPProcessor{

    private RemoteTerminal _remote;
    public AdminClientDHKE(InetAddress serverAddress, int serverPort){
        super(ControlCodes.Encryption_None);
        _remote = new RemoteTerminal(serverAddress, serverPort);

        _udpClient.Send(new byte[]{DHKE_Receive.DPRequest}, _remote);
    }
    public AdminClientDHKE(int listeningPort, byte encryptionType) {
        super(listeningPort, encryptionType);
    }


}
