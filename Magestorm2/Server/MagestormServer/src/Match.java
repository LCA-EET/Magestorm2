import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;

public class Match extends TimedObject{
    protected final byte _objectIDAsByte;
    protected final int _creatorID;
    protected final byte _sceneID;
    protected long _expirationTime;
    protected final long _regenTick;
    protected final byte[] _creatorName;
    protected final byte[] _matchBytes;
    protected byte[] _scoreBytes;
    protected final MatchOptions _matchOptions;
    protected final byte _lastIndex;
    protected ConcurrentHashMap<Byte, MatchTeam> _matchTeams;
    protected final TimedObjectCollection<Byte, MatchCharacter> _matchCharacters;
    protected final ConcurrentHashMap<Integer, MatchCharacter> _unverifiedCharacters;
    protected final ConcurrentHashMap<Byte, RemoteClient> _verifiedClients;
    protected ConcurrentHashMap<Byte, ActivatableObject> _objectStatus;
    protected final ConcurrentHashMap<Integer, Score> _playerScores;
    protected final TimedObjectCollection<Short, Wall> _walls;
    protected final TimedObjectCollection<Short, Sigil> _sigils;
    protected final TimedObjectCollection<Short, CastSpell> _castSpells;
    protected final HashSet<Integer> _playersJoined;
    protected byte _nextPlayerID;
    protected final int _matchPort;
    protected InGamePacketProcessor _processor;
    protected final byte _maxPlayers;
    protected byte _matchType;
    protected short _nextCastID = 0;
    protected short _nextEffectID = 0;
    protected boolean _scoreUpdated = false;
    private long _expCheckElapsed = 0;
    private long _potionCheckElapsed = 0;
    private BigInteger _matchEntryHash;
    private final long _expReportInterval = 30000;
    protected boolean _quickMatch, _potionTaken, _consumablesEnabled;
    protected AntiStack _antiStack;
    protected byte _potionLocation, _potionType;
    protected byte[] _potionBytes;
    protected byte _levelRestriction;

    protected Match(byte matchID, int creatorID, byte[] creatorName, byte sceneID, byte duration, byte matchType,
                    byte matchOptions, byte levelRestriction){
        _objectID = matchID;
        _levelRestriction = levelRestriction;
        _potionTaken = true;
        _objectIDAsByte = (byte)_objectID;
        _playersJoined = new HashSet<>();
        _matchOptions = new MatchOptions(matchOptions);
        if(_matchOptions.IsOptionSet(ControlCodes.MatchOptions_AntiStack)){
            _antiStack = new AntiStack(this);
        }
        _consumablesEnabled = !_matchOptions.IsOptionSet(ControlCodes.MatchOptions_NoConsumables);
        _regenTick = _matchOptions.IsOptionSet(ControlCodes.MatchOptions_FastRegen)?1000:5000;
        _matchPort = GameServer.GetNextMatchPort();
        _matchType = matchType;
        _sceneID = sceneID;
        _castSpells = new TimedObjectCollection<>(30000);
        _walls = new TimedObjectCollection<>(1000);
        _sigils = new TimedObjectCollection<>(1000);
        _matchCharacters = new TimedObjectCollection<>(5000);
        _unverifiedCharacters = new ConcurrentHashMap<>();
        _playerScores = new ConcurrentHashMap<>();
        _maxPlayers = GameServer.RetrieveMaxPlayerData(sceneID);
        _creatorName = creatorName;
        _nextPlayerID = 1;
        _creatorID = creatorID;
        long matchDuration = 3600000 - (duration * 900000);
        _expirationTime = System.currentTimeMillis() + matchDuration;
        SetDurationRemaining(matchDuration);
        LogMessage("Initializing match " + _objectID + " with expiration time: " + _expirationTime + " on port " + _matchPort);
        byte nameBytesLength = (byte)_creatorName.length;
        _matchBytes = new byte[1 + 1 + 8 + 4 + 1 + 1 + 1 + 1 + nameBytesLength + 1];
        _lastIndex = (byte)(_matchBytes.length-1);
        int index = 0;
        _matchBytes[index] = matchID;
        index++;
        _matchBytes[index] = sceneID;
        index++;
        ByteUtils.WriteLongAtIndex_LE(_matchBytes, _expirationTime, index);
        index+=8;
        ByteUtils.WriteIntAtIndex_LE(_matchBytes, creatorID, index);
        index+=4;
        _matchBytes[index] = nameBytesLength;
        index++;
        _matchBytes[index] = matchType;
        index++;
        _matchBytes[index] = levelRestriction;
        index++;
        _matchBytes[index] = matchOptions;
        index++;
        System.arraycopy(_creatorName, 0, _matchBytes, index, nameBytesLength);
        _verifiedClients = new ConcurrentHashMap<>();
        InitTeams();
        _objectStatus = new ConcurrentHashMap<>();
    }
    public void SetMatchPassword(byte[] hashBytes){
        _matchEntryHash = new BigInteger(hashBytes);
    }
    public boolean CheckMatchPassword(BigInteger matchEntryHash){
        return _matchEntryHash.equals(matchEntryHash);
    }
    public boolean IsPasswordRequired(){
        return _matchOptions.IsOptionSet(ControlCodes.MatchOptions_PrivateMatch);
    }
    public String ToString(){
        return "Match ID: " + _objectIDAsByte + ", Scene: " + _sceneID +
                ", Expiration: " + SharedFunctions.DateLongToString(_expirationTime);
    }
    public void ExtendMatch(byte numMinutes){
        long extension = numMinutes * 60000;
        _expirationTime += extension;
        _durationRemaining += extension;
    }

    public byte GetASTeam(){
        return _antiStack.GetTeamToJoin();
    }
    public boolean IsQuickMatch(){
        return _quickMatch;
    }
    public boolean IsOptionEnabled(int optionCode){
        return _matchOptions.IsOptionSet(optionCode);
    }
    public void RemoveCharacterByAccount(int accountID){
        for(MatchCharacter mc : _matchCharacters.values()){
            if(mc.PC().GetAccountID() == accountID){
                mc.SetDurationRemaining(0);
            }
        }
    }
    @Override
    public boolean ReduceDuration(long msReduction) {
        boolean expired = super.ReduceDuration(msReduction);
        if(!expired){
            Tick(msReduction);
            if(ScoreUpdated()){
                MatchManager.UpdateScore(_objectIDAsByte, _scoreBytes);
            }
            if(_matchCharacters.CountdownObjects(msReduction)){
                ArrayList<MatchCharacter> inactiveCharacters = _matchCharacters.GetExpiredObjects();
                byte[] dcPacket = Packets.IGInactivityDisconnectPacket();
                for(MatchCharacter inactive : inactiveCharacters){
                    SendToClient(dcPacket, inactive.GetRemoteClient());
                    LeaveMatchTimeOut(inactive, false);
                }
                SendToAll(Packets.PlayersLeftMatchPacket(inactiveCharacters));
            }
        }
        return expired;
    }
    public Score GetPlayerScore(MatchCharacter mc){
        int characterID = mc.GetCharacterID();
        if(!_playerScores.containsKey(characterID)){
            _playerScores.put(characterID, new Score(mc));
        }
        return _playerScores.get(characterID);
    }
    public MatchTeam GetMatchTeam(byte teamID){
        return _matchTeams.get(teamID);
    }
    
    public void ChangeObjectState(byte objectID, byte status, MatchCharacter verified, byte selfResetInSeconds){
        if(selfResetInSeconds > 0){
            SendToAll(Packets.ObjectStateChangePacket(objectID, status));
        }
        else{
            if(!_objectStatus.containsKey(objectID)){
                _objectStatus.put(objectID, new ActivatableObject(objectID));
                // if selfreset = 0, the object will maintain its state until a player manually resets it
            }
            ActivatableObject toChange = _objectStatus.get(objectID);
            if(toChange.GetStatus() != status){
                _objectStatus.get(objectID).ChangeState(status);
                SendToAll(Packets.ObjectStateChangePacket(objectID, status));
            }
            else{ // this player is out-of-sync with the server.
                SendToPlayer(Packets.ObjectStateChangePacket(objectID, status), verified);
            }
        }
    }

    public void ProcessObjectStatusPacket(MatchCharacter verified){
        ArrayList<Byte> toReturn = new ArrayList<>();
        for(byte objectID : _objectStatus.keySet()){
            byte state = _objectStatus.get(objectID).GetStatus();
            if(state > 0){
                toReturn.add(objectID);
                toReturn.add(state);
            }
        }
        byte[] toSend = Packets.ObjectStatusBytes(toReturn);
        SendToPlayer(toSend, verified);
    }

    private void InitTeams(){
        _matchTeams = new ConcurrentHashMap<>();
        for(byte teamID : MatchTeam.TeamCodes){
            _matchTeams.put(teamID, new MatchTeam(teamID, this));
        }
        LogMessage("Teams initialized.");
    }
    public int CreatorAccountID(){
        return _creatorID;
    }
    public byte NumPlayersInMatch(){
        return (byte)_verifiedClients.size();
    }
    public byte[] ToByteArray(){
        _matchBytes[_lastIndex] = NumPlayersInMatch();
        return _matchBytes;
    }
    //region Scoring
    public void RefreshScoreBytes(int topX){
        ArrayList<byte[]> scoreBytes = new ArrayList<>();
        int arrayLength = 2;
        ArrayList<Score> topXscores = new ArrayList<>(_playerScores.values());
        Collections.sort(topXscores);
        for(int i = 0; i < topXscores.size(); i++){
            Score score = topXscores.get(i);
            byte[] playerScoreBytes = score.GetScorer().GetScoreBytes();
            playerScoreBytes[0] = score.GetKills();
            playerScoreBytes[1] = score.GetDeaths();
            playerScoreBytes[2] = score.GetRaises();
            arrayLength+= playerScoreBytes.length;
            scoreBytes.add(playerScoreBytes);
            if(i > topX){
                break;
            }
        }
        _scoreBytes = new byte[arrayLength];
        int index = 2;
        for(byte[] playerScoreBytes : scoreBytes){
            System.arraycopy(playerScoreBytes, 0, _scoreBytes, index, playerScoreBytes.length);
            index+=playerScoreBytes.length;
        }
        _scoreBytes[0] = InGame_Send.MatchScores;
        _scoreBytes[1] = (byte)scoreBytes.size();
    }
    //endregion
    public boolean HasRoomForAnotherPlayer(){
        return NumPlayersInMatch() < _maxPlayers;
    }
    public MatchCharacter JoinMatch(RemoteClient rc, byte teamID){
        PlayerCharacter joining = GameServer.GetActiveCharacter((int)rc.ObjectID());
        boolean proceed = false;
        byte characterLevel = joining.GetCharacterLevel();
        switch(_levelRestriction){
            case ControlCodes.LevelRestriction_None:
                proceed = true; break;
            case ControlCodes.LevelRestriction_OneToFive:
                if(characterLevel <= 5){
                    proceed = true;
                }
                break;
            case ControlCodes.LevelRestriction_FiveToFifteen:
                if(characterLevel >= 5 && characterLevel <= 15){
                    proceed = true;
                }
                break;
            case ControlCodes.LevelRestriction_TenToTwenty:
                if(characterLevel >= 10 && characterLevel <= 20){
                    proceed = true;
                }
                break;
            case ControlCodes.LevelRestriction_TenToThirty:
                if(characterLevel >= 10 && characterLevel <= 30){
                    proceed = true;
                }
                break;
        }
        if(proceed){
            byte playerID = ObtainNextPlayerID();
            int characterID = joining.GetCharacterID();
            boolean newToMatch;
            if(_playersJoined.contains(characterID)){
                newToMatch = false;
            }
            else{
                newToMatch = true;
                _playersJoined.add(characterID);
            }
            MatchCharacter toAdd = new MatchCharacter(joining, playerID, this,
                    _regenTick, _matchTeams.get(teamID), newToMatch);
            _unverifiedCharacters.put((int)rc.ObjectID(), toAdd);
            LogMessage("Added player " + playerID + " to team " + teamID + ", scene: " + _sceneID);
            return toAdd;
        }
        return null;
    }
    public boolean IsAwaitingVerification(int accountID){
        return _unverifiedCharacters.containsKey(accountID);
    }
    public void UpdatePlayerLocation(MatchCharacter verified, byte[] decrypted){
        int packetID = ByteUtils.ExtractInt(decrypted, 2);
        if(packetID > verified.GetLastPRPacketID()){
            byte pmd = decrypted[6];
            verified.UpdateLastMovementPacketID(packetID, pmd);
            byte controlCode = decrypted[7];
            switch(controlCode){
                case 0: // position only
                    verified.UpdatePosition(decrypted);
                    break;
                case 1: // direction only
                    verified.UpdateDirection(decrypted, 8);
                    break;
                case 2: // position and direction
                    verified.UpdatePosition(decrypted);
                    verified.UpdateDirection(decrypted, 20);
                    break;
            }
            SendToAll(decrypted);
        }
    }
    public boolean JoinAlive(byte teamID){
        return true;
    }
    public void PlayerTapped(MatchCharacter verified){
        if(!verified.IsAlive()){
            verified.MultiplyExperience(0.95f);
            verified.SetToMaxHP();
            SendToAll(Packets.PlayerTapped(verified.GetIDinMatch()));
        }
    }
    public void UpdatePlayerLey(MatchCharacter verified, byte[] decrypted){
        float newLey = ByteUtils.ExtractFloat(decrypted, 2);
        if(newLey >= 0.0f && newLey <= 1.0f){
            verified.SetLey(newLey);
            SendToPlayer(Packets.HPorManaorLeyUpdatePacket(InGame_Send.LeyUpdate,
                    (byte)Math.floor(newLey * 100.0f)), verified);
        }
    }
    private void RemoveAllPlayers(){
        for (MatchCharacter matchCharacter : _matchCharacters.values()){
            matchCharacter.SetDurationRemaining(0);
        }
    }
    public boolean ScoreUpdated(){
        boolean toReturn = _scoreUpdated;
        if(toReturn){
            _scoreUpdated = false;
        }
        return toReturn;
    }
    public void LeaveMatchTimeOut(MatchCharacter departee, boolean send){
        byte id = departee.GetIDinMatch();
        _verifiedClients.remove(id);
        _matchTeams.get(departee.GetTeamID()).RemovePlayer(id);
        Main.AsyncDBUpdater.AddToQueue(new AsyncDBUpdate(ControlCodes.AsyncDBUpdate_Experience, departee, null));
        LogMessage("Player " + id + " has left the match. Players remaining: " + _matchCharacters.size());
        if(send){
            SendToAll(Packets.PlayerLeftMatchPacket(id));
        }
    }
    public void LeaveMatch(MatchCharacter verified, boolean quitGame){
        if(quitGame){
            verified.QuitGame();
        }
        else{
            verified.SetDurationRemaining(0);
        }
    }
    public byte[] PlayersInMatch(byte opCode){
        ArrayList<byte[]> teamBytes = new ArrayList<>();
        int length = 3;
        for(byte teamID : MatchTeam.TeamCodes){
            byte[] teamPlayers = _matchTeams.get(teamID).GetPlayerBytes();
            teamBytes.add(teamPlayers);
            length+=teamPlayers.length;
        }
        byte[] toReturn = ByteUtils.ArrayListToByteArray(teamBytes, length, 3);
        toReturn[0] = opCode;
        toReturn[1] = _objectIDAsByte;
        toReturn[2] = GetTeamsAliveByte();
        return toReturn;
    }
    protected byte GetTeamsAliveByte(){
        return 7;
    }
    public void SendAllPlayerData(MatchCharacter verified){
        ArrayList<byte[]> playerData = new ArrayList<>();
        int dataLength = 0;
        byte requesterID = verified.GetIDinMatch();
        for(MatchCharacter mc : _matchCharacters.values()){
            if(mc.GetIDinMatch() != requesterID){
                byte[] playerDataBytes = mc.GetPlayerData();
                if((playerData.size() + playerDataBytes.length + 2) > GameServer.MaxUDPPayload){
                    SendToPlayer(Packets.AllPlayersInMatch(playerData, dataLength), verified);
                    dataLength = 0;
                }
                dataLength += playerDataBytes.length;
                playerData.add(playerDataBytes);
            }
            else{
                Main.LogDebug("SendAllPlayerData: Skipped data for requester " + requesterID);
            }
        }
        if(dataLength > 0){
            SendToPlayer(Packets.AllPlayersInMatch(playerData, dataLength), verified);
            Main.LogDebug("SendAllPlayerData: Sending data to requester " + requesterID);
        }
        if(!_potionTaken){
            SendToPlayer(_potionBytes, verified);
        }
    }
    public void SendPlayerData(MatchCharacter verified, byte idInMatch){
        MatchCharacter subject = _matchCharacters.get(idInMatch);
        if(subject != null){
            SendToPlayer(Packets.PlayerDataPacket(subject.GetPlayerData(), subject.IsNewToMatch()), verified);
        }
    }
    public synchronized byte ObtainNextPlayerID(){
        while(_matchCharacters.containsKey(_nextPlayerID)){
            _nextPlayerID = (byte)(_nextPlayerID > 100 ? 1 : _nextPlayerID + 1);
        }
        byte toReturn = _nextPlayerID;
        _nextPlayerID ++;
        return toReturn;
    }
    public void MarkExpired(){
        MatchManager.UpdatesNeeded = true;
        LogMessage("The match has ended. Notifying players...");
        ArrayList<RemoteClient> remainingClients = new ArrayList<>(_verifiedClients.values());
        MatchEndedNotification(remainingClients);
        RemoveAllPlayers();
        _processor.TerminateProcessor();
    }
    protected void MatchEndedNotification(ArrayList<RemoteClient> remainingClients){
        SendToCollection(Packets.MatchEndedPacket((byte)(0)), remainingClients);
    }
    public boolean IsPlayerOnTeam(byte idInMatch, byte teamID){
        return _matchTeams.get(teamID).PlayerIDUsed(idInMatch);
    }

    public boolean IsPlayerVerified(byte playerID){
        MatchCharacter toCheck = _matchCharacters.get(playerID);
        if(toCheck != null){
            toCheck.ResetDuration();
            return true; // the player is verified by the fact they are in the _matchCharacters collection
        }
        else{
            LogMessage("toCheck in IsPlayerVerified is null, for player: " + playerID);
        }
        return false;
    }
    public void MarkPlayerVerified(byte playerID, byte teamID, int accountID, RemoteClient remote){
        LogMessage("MarkPlayerVerified: Fetching player " + playerID);
        MatchCharacter toVerify = _unverifiedCharacters.get(accountID);
        if(toVerify != null){
            toVerify.MarkVerified(remote);
            _matchCharacters.put(playerID, toVerify);
            MatchTeam team = _matchTeams.get(teamID);
            _unverifiedCharacters.remove(accountID);
            _verifiedClients.put(playerID, toVerify.GetRemoteClient());
            team.AddPlayer(playerID, toVerify);
            team.RegisterVerifiedClient(playerID, toVerify.GetRemoteClient());
        }

    }

    public void ListPlayersInMatch(){
        StringBuilder sb = new StringBuilder("Players in Match " + _objectIDAsByte + "\n");
        for(MatchCharacter mc : _matchCharacters.values()){
            sb.append(mc.toString());
        }
        System.out.println(sb);
    }
    public short SpellCast(MatchCharacter caster, Spell spellReference, byte[] decrypted){
        short castID = IncrementCastID();
        switch(spellReference.SpellType()){
            case ControlCodes.SpellTypes_Resurrection:
                if(_matchOptions.IsOptionSet(ControlCodes.MatchOptions_NoResurrection)){
                    castID = -1;
                }
                else{
                    _castSpells.put(castID, new HealingSpell(caster, castID, spellReference, this));
                }
                break;
            case ControlCodes.SpellTypes_HarmfulSigil:
            case ControlCodes.SpellTypes_Sigil:
                if(caster.CanCastAdditionalSigil()) {
                    _sigils.put(castID, new Sigil(caster, castID, spellReference, this, decrypted));
                }
                else{
                    castID = -1;
                    SendToPlayer(Packets.MaxCastPacket(spellReference.SpellType()), caster);
                }
                break;
            case ControlCodes.SpellTypes_Projectile:
            case ControlCodes.SpellTypes_PBAoE:
                if(spellReference.IsDamaging()){
                    _castSpells.put(castID, new DamagingSpell(caster, castID, spellReference, this));
                }
                else if(spellReference.IsHealing()){
                    if(_matchOptions.IsOptionSet(ControlCodes.MatchOptions_NoHealOther)){
                        castID = -1;
                    }
                    else{
                        _castSpells.put(castID, new HealingSpell(caster, castID, spellReference, this));
                    }
                }
                break;
            case ControlCodes.SpellTypes_SelfHeal:
                HealingSpell selfHeal = new HealingSpell(caster, castID, spellReference, this);
                selfHeal.ProcessSpell(caster);
                break;
            case ControlCodes.SpellTypes_SelfResist:
                ResistanceSpell resistanceSpell = new ResistanceSpell(caster, castID, spellReference, this);
                resistanceSpell.ProcessSpell(caster);
                break;
            case ControlCodes.SpellTypes_Resistable:
                _castSpells.put(castID, new ResistableSpell(caster, castID, spellReference, this));
                break;
            case ControlCodes.SpellTypes_HitScan:
            case ControlCodes.SpellTypes_Bolt:
                _castSpells.put(castID, new DamagingSpell(caster, castID, spellReference, this));
                break;
            case ControlCodes.SpellTypes_Self:
                CastSpell selfCast = new CastSpell(caster, castID, spellReference, this);
                selfCast.ProcessSpell(caster);
                break;
            case ControlCodes.SpellTypes_Summon:

                break;
            case ControlCodes.SpellTypes_SolidWall:
            case ControlCodes.SpellTypes_NonSolidWall:
                if(caster.CanCastAdditionalWall()){
                    byte[] prBytes = new byte[24];
                    System.arraycopy(decrypted, ControlCodes.CastPayloadStartIndex, prBytes, 0, 24);
                    Wall wall = new Wall(caster, castID, spellReference, this, prBytes);
                    if(wall.IsSolidWall() && _matchOptions.IsOptionSet(ControlCodes.MatchOptions_NoSolidWalls)){
                        castID = -1;
                    }
                    else{
                        //_castSpells.put(castID, wall);
                        _walls.put(castID, wall);
                    }
                }
                else{
                    castID = -1;
                    SendToPlayer(Packets.MaxCastPacket(spellReference.SpellType()), caster);
                }
                break;
        }
        return castID;
    }
    public MatchCharacter GetCharacterAndReset(byte playerID){
        MatchCharacter toReturn = _matchCharacters.get(playerID);
        if(toReturn != null){
            toReturn.ResetDuration();
        }
        return toReturn;
    }
    public void SendToAll(byte[] toEncrypt){
        _processor.EnqueueForSend(toEncrypt, _verifiedClients.values());
    }
    public void SendToPlayer(byte[] toEncrypt, MatchCharacter recipient){
        _processor.EnqueueForSend(toEncrypt, recipient.GetRemoteClient());
    }

    public void SendToPlayer(byte[] toEncrypt, byte playerID){
        SendToPlayer(toEncrypt, _matchCharacters.get(playerID));
    }
    public void SendToClient(byte[] toEncrypt, RemoteClient remote){
        _processor.EnqueueForSend(toEncrypt, remote);
    }
    protected void SendToCollection(byte[] toEncrypt, Collection<RemoteClient> recipients){
        _processor.EnqueueForSend(toEncrypt, recipients);
    }
    public void HandleWallAndSigilRequest(MatchCharacter verified){
        SendTOC(InGame_Send.WallRequestResponse, _walls, verified);
        SendTOC(InGame_Send.SigilRequestResponse, _sigils, verified);
    }
    public void SendTOC(byte opCode, TimedObjectCollection<? extends Number, ? extends TimedObject> collection,
                        MatchCharacter recipient){
        if(!collection.isEmpty()){
            int maxPayloadLength = GameServer.MaxUDPPayload - 2;
            ArrayList<byte[]> payload = new ArrayList<>();
            int payloadLength = 0;
            for(TimedObject obj : collection.values()){
                byte[] objectBytes = obj.GetBytes();
                if((payloadLength + objectBytes.length) > maxPayloadLength){
                    SendToPlayer(Packets.TimedObjectDataPacket(opCode, payload, payloadLength), recipient);
                    payload.clear();
                }
                payloadLength += objectBytes.length;
                payload.add(objectBytes);
            }
            SendToPlayer(Packets.TimedObjectDataPacket(opCode, payload, payloadLength), recipient);
        }
    }
    public void Tick(long msElapsed){
        CountDownTimedObjects(msElapsed);
        PlayerTick(msElapsed);
        ExpTick(msElapsed);
        if(_consumablesEnabled){
            PotionCheck(msElapsed);
        }
    }
    private void PotionCheck(long msElapsed){
        if(_potionTaken){
            _potionCheckElapsed += msElapsed;
            if(_potionCheckElapsed >= 120000){
                _potionCheckElapsed = 0;
                _potionType = SharedFunctions.GetRandomByte(1, ControlCodes.Potion_Rejuvenation);
                _potionLocation = SharedFunctions.GetRandomByte(1, 10);
                _potionBytes = Packets.PotionSpawnPacket(_potionType, _potionLocation);
                _potionTaken = false;
                Main.LogMessage("Sending potion spawn packet. Type: " + _potionType + ", Location: " + _potionLocation);
                SendToAll(_potionBytes);
            }
        }

    }

    public void PotionTaken(MatchCharacter takenBy){
        takenBy.PickedUpPotion(_potionType);
        _potionTaken = true;
        _potionCheckElapsed = 0;
        _potionLocation = 0;
        SendToAll(Packets.PotionTakenPacket(takenBy.GetIDinMatch(), _potionType));
        _potionType = ControlCodes.Potion_None;
    }
    private void ExpTick(long msElapsed){
        _expCheckElapsed += msElapsed;
        if(_expCheckElapsed >= _expReportInterval){
            _expCheckElapsed = 0;
            for(MatchCharacter mc : _matchCharacters.values()){
                float experience = mc.ReportXP();
                if(experience != 0){
                    SendToPlayer(Packets.ExperienceUpdatePacket(experience), mc);
                }
            }
        }
    }

    public Wall GetWall(short wallID){
        return _walls.get(wallID);
    }
    private short IncrementCastID(){
        _nextCastID++;
        return _nextCastID;
    }
    public short IncrementEffectID(){
        _nextEffectID++;
        return _nextEffectID;
    }
    private void PlayerTick(long msElapsed){
        for(MatchCharacter mc : _matchCharacters.values()){
            mc.CountdownEffects(msElapsed);
            boolean hpChanged = false;
            boolean manaChanged = false;
            if(mc.IsAliveButInjured()){
                hpChanged = mc.RegenerateHP(msElapsed);
            }
            if(mc.IsAlive() && !mc.HasFullSP()){
                manaChanged = mc.RegenerateSP(msElapsed);
            }
            if(hpChanged || manaChanged){
                if(hpChanged && manaChanged){
                    SendToPlayer(Packets.HPandManaUpdatePacket(mc.GetCurrentHPPct(), mc.GetCurrentManaPct()), mc);
                }
                else if (hpChanged) {
                    SendToPlayer(Packets.HPorManaorLeyUpdatePacket(InGame_Send.HPUpdate, mc.GetCurrentHPPct()), mc);
                }
                else{
                    SendToPlayer(Packets.HPorManaorLeyUpdatePacket(InGame_Send.ManaUpdate, mc.GetCurrentManaPct()), mc);
                }
            }
        }
    }
    private void CountDownTimedObjects(long msElapsed){
        ProcessExpirations(msElapsed, InGame_Send.WallExpired, _walls);
        ProcessExpirations(msElapsed, InGame_Send.SigilExpired, _sigils);
        _castSpells.CountdownObjects(msElapsed);
    }
    private void ProcessExpirations(long msElapsed, byte opCode, TimedObjectCollection<Short, ? extends TimedObject> collection){
        if(collection.CountdownObjects(msElapsed)){
            SendToAll(Packets.TimedObjectExpirationPacket(opCode, collection.GetExpiredIDs()));
        }
    }
    public CastSpell GetCastSpell(short id)
    {
        return _castSpells.get(id);
    }
    public MatchCharacter GetMatchCharacter(byte id){
        return _matchCharacters.get(id);
    }
    public RemoteClient GetVerifiedClient(byte idInMatch){
        return _verifiedClients.get(idInMatch);
    }
    public Collection<RemoteClient> GetVerifiedClients(){
        return _verifiedClients.values();
    }
    public byte GetSceneID(){
        return _sceneID;
    }
    public Sigil GetSigil(short sigilID){
        return _sigils.get(sigilID);
    }

    public void PlayerHit(MatchCharacter hitPlayer, short castID, boolean wall){
        CastSpell spell = !wall?GetCastSpell(castID):GetWall(castID);
        if(spell != null){
            spell.ProcessSpell(hitPlayer);
            if(spell.GetBaseSpell().IsDamaging()){
                byte[] packet = Packets.HitNotificationPacket(hitPlayer.GetIDinMatch(), spell.GetCasterID());
                SendToPlayer(packet, hitPlayer);
            }
        }
        else{
            Main.LogError("Match.PlayerHit: Spell " + castID + " is null.");
        }
    }

    public boolean IsCharacterAlive(byte idInMatch){
        if(idInMatch == 0){
            return true;
        }
        MatchCharacter toCheck = _matchCharacters.get(idInMatch);
        if(toCheck != null){
            return toCheck.IsAlive();
        }
        return false;
    }

    protected void PlayerKilled(MatchCharacter killed, MatchCharacter killer){
        SendToAll(Packets.PlayerKilledPacket(killed.GetIDinMatch(), killer.GetIDinMatch()));
        if(killer.GetIDinMatch() != killed.GetIDinMatch()){
            GetPlayerScore(killer).IncrementKills();
            killer.GetTeam().GetScore().IncrementKills();
            killer.AdjustExperience(killed.GetMaxHP() * (int)(1 + Math.floor(killed.GetLevel() / 8.0f)));
        }
        GetPlayerScore(killed).IncrementDeaths();
        killed.GetTeam().GetScore().IncrementDeaths();
        RefreshScoreBytes(10);
        _scoreUpdated = true;
    }

    public byte GetMatchType(){
        return _matchType;
    }

    public void SendPlayerToValhalla(MatchCharacter player){
        SendToPlayer(Packets.SendToValhallaPacket(), player);
        if(!player.IsAlive()){
            player.Heal(player.GetMaxHP(), null);
        }
    }

    public boolean ParseCommand(String command, String[] params, MatchCharacter verified, byte senderID){
        Main.LogMessage("Command: " + command);
        switch(command){
            case "endmatch":
                _durationRemaining = 0;
                return true;
            case "setexp":
                verified.SetExperience(Integer.parseInt(params[1]));
                return true;
            case "adjustexp":
                verified.AdjustExperience(Float.parseFloat(params[1]));
                return true;
            case "1hp":
                verified.TakeDamage(verified.GetCurrentHP() - 1, verified);
                return true;
            case "revive":
                verified.Revive(senderID, 1);
                return true;
            case "killself":
                verified.TakeDamage((short)30000, verified);
                return true;
            case "effect":
                byte effectCode = Byte.parseByte(params[1]);
                byte duration = Byte.parseByte(params[2]);
                byte degree = Byte.parseByte(params[3]);
                SendToAll(Packets.ApplyEffectPacket(senderID, senderID, effectCode, duration, degree));
                return true;
            case "o":
                SendTeamMessage(params, " ", 1, senderID, MatchTeam.Order);
                return true;
            case "c":
                SendTeamMessage(params, " ", 1, senderID, MatchTeam.Chaos);
                return true;
            case "b":
                SendTeamMessage(params, " ", 1, senderID, MatchTeam.Balance);
                return true;
            case "spawnpotion":
                _potionCheckElapsed = 120000;
                return true;
        }
        return false;
    }


    private void SendTeamMessage(String[] params, String delimeter, int startIndex, byte senderID, byte teamID){
        byte[] messageBytes = ByteUtils.UTF8toBytes(params, delimeter, startIndex);
        SendToCollection(Packets.TeamChatPacket(messageBytes, senderID, teamID),
                _matchTeams.get(teamID).GetRemoteClients());
        MatchCharacter sender = GetMatchCharacter(senderID);
        if(sender != null){
            if(sender.GetTeamID() != teamID){
                SendToPlayer(Packets.TeamChatPacket(messageBytes, senderID, teamID), sender);
            }
        }
    }
    public void HandleBanish(byte[] decrypted){
        byte casterID = decrypted[1];
        MatchCharacter caster = GetMatchCharacter(casterID);
        if(caster != null){
            if(caster.IsAlive()){
                MatchCharacter devoured = GetMatchCharacter(decrypted[2]);
                if(devoured != null){
                    if(!devoured.IsAlive()){
                        byte skillLevel = caster.GetSkillLevel(ControlCodes.Discipline_Necromancy);
                        short manaRecovered = 0;
                        if(skillLevel == 2){
                            manaRecovered = devoured.GetLevel();
                        }
                        else if (skillLevel == 3){
                            manaRecovered = (short) (devoured.GetLevel() * 2);
                        }
                        caster.AddMana(manaRecovered);
                        SendPlayerToValhalla(devoured);
                        SendToPlayer(Packets.HPandManaUpdatePacket(devoured.GetCurrentHPPct(),
                                devoured.GetCurrentManaPct()), devoured);
                        caster.AdjustExperience(manaRecovered * 2);
                    }
                }
            }
        }
    }
    public void LogMessage(String toLog){
        Main.LogMessage("Match " + _objectID +": " + toLog);
    }
    public void LogError(String toLog){
        Main.LogError("Match " + _objectID + ": " + toLog);
    }
    public byte GetMatchID(){
        return _objectIDAsByte;
    }
    @Override
    public String toString(){
        String toReturn = "Match ID: " + _objectID + System.lineSeparator();
        toReturn = toReturn.concat(_matchCharacters.toString());
        return toReturn;
    }
}
