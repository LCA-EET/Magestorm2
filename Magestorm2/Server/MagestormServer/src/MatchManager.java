import javax.sound.sampled.Control;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class MatchManager{
    private static TimedObjectCollection<Byte, Match> _activeMatches;
    private static byte _nextMatchID = 1;
    private static byte _maxMatches;
    private static byte _qmID;
    private static ConcurrentHashMap<Byte, byte[]> _scores;
    public static boolean UpdatesNeeded;

    public static void init(byte maxMatches){
        UpdatesNeeded = false;
        _scores = new ConcurrentHashMap<>();
        _maxMatches = maxMatches;
        _activeMatches = new TimedObjectCollection<>(1000);
        new MatchMonitor();
    }
    public static byte GetQMID(){
        return _qmID;
    }
    public static void SetQMID(byte qmID){
        _qmID = qmID;
    }
    public static void UpdateScore(Byte matchID, byte[] scoreBytes){
        _scores.put(matchID, scoreBytes);
    }
    public static byte[] GetScoreBytes(Byte matchID){
        return _scores.get(matchID);
    }

    public static void SendMatchListToClient(RemoteClient rc){
        GameServer.PGP.EnqueueForSend(Packets.MatchDataPacket(_activeMatches.values()), rc);
    }
    public static void RemoveCharactersForAccount(int accountID){
        for(Match match : _activeMatches.values()){
            match.RemoveCharacterByAccount(accountID);
        }
    }

    public static void EndMatch(byte matchID){
        if (_activeMatches.containsKey(matchID)) {
            _activeMatches.get(matchID).SetDurationRemaining(0);
        }
    }
    public static void ExtendMatch(byte matchID, byte numMinutes)
    {
        if(_activeMatches.containsKey(matchID)){
            _activeMatches.get(matchID).ExtendMatch(numMinutes);
        }
    }


    public static void ListMatchCharacters(){
        for(Match m : _activeMatches.values()){
            m.ListPlayersInMatch();
        }
    }

    public static void PrintMatchList(){
        StringBuilder sb = new StringBuilder();
        for(Match m : _activeMatches.values()){
            sb.append(m.ToString());
        }
        System.out.println(sb);
    }
    public static RemoteClient Subscribe(int accountID, boolean subscribe, int charID){
        Main.LogMessage("MatchManager.Subscribe: " + charID +", " + subscribe);
        RemoteClient rc = RemoteClientManager.GetClient(accountID);

        if(rc != null){
            if(subscribe){
                rc.SubscribeToMatches();
                GameServer.AddActiveCharacter(accountID, CharacterManager.GetCharacter(charID));
                GameServer.PGP.EnqueueForSend(Packets.AcknowledgeSubscriptionPacket(), rc);
            }
            else{
                rc.UnsubscribeFromMatches();
            }
        }
        else{
            Main.LogMessage("MatchManager.Subscribe: rc is null for account id: " + accountID);
        }
        return rc;
    }
    public static boolean IsPasswordProtected (byte matchID){
        if(_activeMatches.containsKey(matchID)){
            return _activeMatches.get(matchID).IsPasswordRequired();
        }
        return false;
    }
    public static void NotifySubscribers(){
        Iterable<RemoteClient> connectedClients = RemoteClientManager.GetConnectedClients();
        ArrayList<RemoteClient> subscribedClients = new ArrayList<>();
        for (RemoteClient rc : connectedClients) {
            if (rc.IsSubscribedToMatches()) {
                subscribedClients.add(rc);
            }
        }
        GameServer.PGP.EnqueueForSend(Packets.MatchDataPacket(_activeMatches.values()), subscribedClients);
        UpdatesNeeded = false;
    }
    public static void MakePrivate(Match created, byte[] payload){
        if(created != null){
            byte[] hashBytes = new byte[32];
            System.arraycopy(payload, 9, hashBytes, 0, 32);
            created.SetMatchPassword(hashBytes);
        }
    }
    public static Match RequestMatchCreation(int accountID, byte sceneID, byte duration,
                                            byte matchType,  byte levelRestriction, byte matchOptions){
        RemoteClient rc = RemoteClientManager.GetClient(accountID);
        if(rc != null){
            if(CheckOtherMatchesCreatedByAccount(accountID)){
                GameServer.PGP.EnqueueForSend(Packets.MatchAlreadyCreatedPacket(), rc);
            }
            else{
                if(_activeMatches.size() >= _maxMatches){
                    GameServer.PGP.EnqueueForSend(Packets.MatchLimitReachedPacket(), rc);
                }
                else{
                    byte matchID = NextMatchID();
                    Main.LogMessage("Attempting to create match " + matchID + ", scene " + sceneID + "...");
                    Match newlyCreated = null;
                    PlayerCharacter activeCharacter = GameServer.GetActiveCharacter(accountID);
                    switch(matchType){
                        case ControlCodes.MatchType_DeathMatch:
                            newlyCreated = new DeathMatch(matchID, accountID, activeCharacter.GetNameBytes(),
                                    sceneID, duration, matchOptions, levelRestriction);
                            break;
                        case ControlCodes.MatchType_FreeForAll:
                            newlyCreated = new FreeForAll(matchID, accountID, activeCharacter.GetNameBytes(),
                                    sceneID, duration, matchOptions, levelRestriction);
                            break;
                        case ControlCodes.MatchType_CaptureTheFlag:
                            newlyCreated = new CaptureTheFlag(matchID, accountID, activeCharacter.GetNameBytes(),
                                    sceneID, duration, matchOptions, levelRestriction);
                            break;
                    }
                    Main.LogMessage("Match " + matchID + " created by account " + accountID );
                    AddMatch(matchID, newlyCreated);
                    return newlyCreated;
                }
            }
        }
        return null;
    }
    public static void DeleteMatch(int accountID, RemoteClient rc){
        Match toDelete = null;
        for(Match match : _activeMatches.values()){
            if(match.CreatorAccountID() == accountID){
                if(match.NumPlayersInMatch() == 0){
                    toDelete = match;
                }
                else{
                    GameServer.PGP.EnqueueForSend(Packets.MatchStillHasPlayersPacket(), rc);
                }
            }
        }
        if(toDelete != null){
            toDelete.SetDurationRemaining(0);
        }
    }
    public static void AddQuickMatch(){
        byte matchID = NextMatchID();
        AddMatch(matchID, new FreeForAll(matchID, 0, (byte)2, (byte)3, (byte)0, ControlCodes.LevelRestriction_None));
    }
    private static void AddMatch(byte matchID, Match newlyCreated){
        _activeMatches.put(matchID, newlyCreated);
        UpdatesNeeded = true;
    }
    private static boolean CheckOtherMatchesCreatedByAccount(int accountID){
        for(Match match : _activeMatches.values()){
            if(match.CreatorAccountID() == accountID){
                return true;
            }
        }
        return false;
    }

    private synchronized static byte NextMatchID(){
        byte toReturn = _nextMatchID;
        _nextMatchID++;
        if(_nextMatchID > 100){
            _nextMatchID = 1;
        }
        return toReturn;
    }

    public static Match GetMatch(byte matchID){
        return _activeMatches.get(matchID);
    }

    public static TimedObjectCollection<Byte, Match> GetMatches(){
        return _activeMatches;
    }
}
