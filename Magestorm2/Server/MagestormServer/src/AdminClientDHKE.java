import java.net.DatagramSocket;
import java.net.SocketException;

public class AdminClientDHKE extends UDPProcessor{

    public AdminClientDHKE(){
        super(ControlCodes.Encryption_None);
    }
    public AdminClientDHKE(int listeningPort, byte encryptionType) {
        super(listeningPort, encryptionType);
    }


}
