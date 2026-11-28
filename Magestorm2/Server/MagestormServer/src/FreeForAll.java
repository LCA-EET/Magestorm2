import javax.sound.sampled.Control;

public class FreeForAll extends Match{

    protected FreeForAll(byte matchID, int creatorID, byte sceneID, byte duration, byte matchOptions,
                         byte levelRestriction){
        this(matchID, creatorID, ByteUtils.UTF8toBytes("QuickMatch"), sceneID, duration,  matchOptions, levelRestriction);
        _quickMatch = true;
        MatchManager.SetQMID(matchID);
    }

    public FreeForAll(byte matchID, int creatorID, byte[] creatorName, byte sceneID,  byte duration, byte matchOptions,
                      byte levelRestriction) {
        super(matchID, creatorID, creatorName, sceneID, duration, ControlCodes.MatchType_FreeForAll, matchOptions,
                levelRestriction);
        Main.LogMessage("Initializing FFA");
        _processor = new InGamePacketProcessor(_matchPort, this);
    }

    @Override
    public MatchCharacter JoinMatch(RemoteClient rc, byte teamID) {
        Main.LogMessage("Joining FFA " + _objectIDAsByte + ", scene: " + _sceneID);
        MatchCharacter mc = super.JoinMatch(rc, teamID);
        if(mc != null){
            GameServer.PGP.EnqueueForSendWithChecksum(Packets.FFAEntryPacket(_sceneID, mc, _matchPort, _processor.GetSymmetricKey(), _matchType,
                    _objectIDAsByte, _expirationTime, _levelRestriction), rc);
        }
        return mc;
    }
}
