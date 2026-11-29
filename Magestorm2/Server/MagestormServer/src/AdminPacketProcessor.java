public class AdminPacketProcessor extends UDPProcessor{
    public AdminPacketProcessor(int port){
        super(port, ServerParams.Encryption);
    }
    @Override
    protected boolean ProcessPacket(UDPTransmission received){
        PreProcess(received);
        switch(_opCode){
            case Admin_Receive.LogIn:
                return true;
            case Admin_Receive.ListThreads:
                return true;
            case Admin_Receive.EndMatch:
                return true;
        }
        return false;
    }
}
