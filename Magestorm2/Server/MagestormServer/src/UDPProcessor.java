import java.math.BigInteger;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class UDPProcessor extends RegisteredThread{

    protected RegisteredThread _processor, _sender, _listener;
    protected RemoteClient _remote;
    protected UDPClient _udpClient;
    protected BlockingQueue<OutgoingPacket> _outgoingPackets;
    protected BlockingQueue<UDPTransmission> _toProcess;
    protected byte[] _decrypted;
    protected int _listeningPort;
    protected byte _opCode;
    protected Cryptographer _cryptographer;

    public UDPProcessor(byte encryptionType){
        Initialize(GetSocketPort(), encryptionType);
    }

    public UDPProcessor(int listeningPort, byte encryptionType){
        Initialize(listeningPort, encryptionType);
    }
    private void Initialize(int listeningPort, byte encryptionType){
        _cryptographer = new Cryptographer(encryptionType);
        _listeningPort = listeningPort;
        _udpClient = new UDPClient(listeningPort, this);
        _outgoingPackets = new LinkedBlockingQueue<>();
        _toProcess = new LinkedBlockingQueue<>();
        _terminated = false;
        _listener = new RegisteredThread(_udpClient);
        _listener.start();
        _processor = new RegisteredThread(this);
        _processor.start();
        _sender = new RegisteredThread(new PacketSender(_udpClient, this));
        _sender.start();
    }
    public byte[] GetSymmetricKey(){
        return _cryptographer.GetCipher().GetSecretSymmetricKeyBytes();
    }
    public BigInteger GetSymmetricKeyBI(){
        return _cryptographer.GetCipher().GetSecretSymmetricKeyBI();
    }
    public void TerminateProcessor(){
        Main.LogMessage("Terminating UDPProcessor for port: " + _listeningPort);
        _listener.interrupt();
        _processor.interrupt();
        _sender.interrupt();
    }
    protected boolean PreProcess(UDPTransmission received){
        _decrypted = _cryptographer.Decrypt(received.GetData());
        _opCode = _decrypted[0];
        return true;
    }

    protected int GetSocketPort(){
        boolean bound = false;
        while (!bound){
            int port = SharedFunctions.GetRandomInt(10000, 20000);
            try{
                DatagramSocket ds = new DatagramSocket(port);
                ds.close();
                return port;
            } catch (SocketException e) { }
        }
        return 0;
    }
    protected RemoteClient LoggedInClient(){
        int accountID = ByteUtils.ExtractInt(_decrypted, 1);
        return RemoteClientManager.GetClient(accountID);
    }
    public BlockingQueue<OutgoingPacket> OutgoingQueue(){
        return _outgoingPackets;
    }
    public void EnqueueForSendWithChecksum(byte[] toEncrypt, RemoteClient rc){
        byte[] toEncryptWithChecksum = Cryptographer.ApplyChecksum(toEncrypt);
        EnqueueForSend(toEncryptWithChecksum, rc);
    }
    public void EnqueueForSend(byte[] toEncrypt, Iterable<RemoteClient> recipients){
        _outgoingPackets.add(new OutgoingPacket(_cryptographer.Encrypt(toEncrypt), recipients));
    }
    public void EnqueueForSend(byte[] toEncrypt, RemoteClient rc){
        _outgoingPackets.add(new OutgoingPacket(_cryptographer.Encrypt(toEncrypt), rc));
    }

    protected boolean ProcessPacket(UDPTransmission received){
        Main.LogError("UDPProcessor.ProcessPacket(): Unimplemented packet handler.");
        return true;
    }

    public void EnqueuePacket(UDPTransmission received){
        _toProcess.add(received);
    }

    @Override
    public void run(){
        Register("UDPProcessor, port " + _listeningPort);
        while(!_terminated){
            try{
                ProcessPacket(_toProcess.take());
            }
            catch(InterruptedException ie){
                OnInterrupt();
                Main.LogMessage("Terminating UDPProcessor on port " + _listeningPort);
            }
            catch(Exception ex){
                Main.LogError(ex.getMessage());
                Main.LogStackTrace(ex);
            }
        }
        Main.LogMessage("UDPProcessor on port " + _listeningPort + " has terminated.");
        Deregister();
    }
}
