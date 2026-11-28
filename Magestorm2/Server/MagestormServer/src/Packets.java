import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;

public class Packets {


    private static final byte[] AccountCreated_Bytes = new byte[]{Pregame_Send.AccountCreated};
    private static final byte[] CreationFailed_Bytes = new byte[]{Pregame_Send.CreationFailed};
    private static final byte[] AccountExistsPacket_Bytes = new byte[]{Pregame_Send.AccountAlreadyExists};
    private static final byte[] AlreadyLoggedInPacket_Bytes = new byte[]{Pregame_Send.AlreadyLoggedIn};
    private static final byte[] LoginFailedPacket_Bytes = new byte[]{Pregame_Send.LogInFailed};
    private static final byte[] CharacterExistsPacket_Bytes = new byte[]{Pregame_Send.CharacterExists};
    private static final byte[] PGInactivityDisconnect_Bytes = new byte[]{Pregame_Send.InactivityDisconnect};

    private static final byte[] MatchAlreadyCreated_Bytes = new byte[]{Pregame_Send.MatchAlreadyCreated};
    private static final byte[] MatchLimitReached_Bytes = new byte[]{Pregame_Send.MatchLimitReached};
    private static final byte[] MatchStillHasPlayers_Bytes = new byte[]{Pregame_Send.MatchStillHasPlayers};
    private static final byte[] BannedForCheating_Bytes = new byte[]{Pregame_Send.BannedForCheating};
    private static final byte[] BannedForBehavior_Bytes = new byte[]{Pregame_Send.BannedForBehavior};
    private static final byte[] MatchIsFull_Bytes = new byte[]{Pregame_Send.MatchIsFullPacket};
    private static final byte[] AcknowledgeSubscription_Bytes = new byte[]{Pregame_Send.AcknowledgeSubscription};
    private static final byte[] AccountBanned = new byte[]{Pregame_Send.AccountBan};
    private static final byte[] PingReply = new byte[]{InGame_Send.PingReply};
    private static final byte[] IncorrectMatchPassword = new byte[]{Pregame_Send.IncorrectMatchPassword};
    private static byte[] VersionCheckBytes;
    public static byte[] IncorrectMatchPasswordPacket(){
        return IncorrectMatchPassword;
    }
    public static byte[] AccountBannedPacket(){
        return AccountBanned;
    }
    public static byte[] AcknowledgeSubscriptionPacket(){return AcknowledgeSubscription_Bytes;}
    public static byte[] MessagePacket(byte[] decrypted, int messageLength){
        byte[] toEncrypt = ExtractBytes(decrypted, 0, messageLength);
        return toEncrypt;
    }
    public static byte[] BannedForCheatingPacket() {return BannedForCheating_Bytes;}
    public static byte[] BannedForBehaviorPacket() {return BannedForBehavior_Bytes;}

    public static byte[] MatchStillHasPlayersPacket() {return MatchStillHasPlayers_Bytes;}
    public static byte[] PGInactivityDisconnectPacket() { return PGInactivityDisconnect_Bytes;}

    public static byte[] LoginFailedPacket(){
        return LoginFailedPacket_Bytes;
    }

    public static byte[] AccountExistsPacket(){
        return AccountExistsPacket_Bytes;
    }

    public static byte[] AccountCreatedPacket(){
        return AccountCreated_Bytes;
    }

    public static byte[] CreationFailedPacket(){
        return CreationFailed_Bytes;
    }

    public static byte[] AlreadyLoggedInPacket(){
        return AlreadyLoggedInPacket_Bytes;
    }

    public static byte[] VersionCheckPacket(){
        return VersionCheckBytes;
    }

    public static void BuildVersionCheckPacket(){
        byte clientVersionLength = (byte)ServerParams.ExpectedClientVersion.length;
        byte updateURLLength = (byte)ServerParams.UpdateURL.length;
        VersionCheckBytes = new byte[1 + 1 + clientVersionLength + 1 + updateURLLength];
        VersionCheckBytes[0] = Pregame_Send.VersionCheckResult;
        VersionCheckBytes[1] = clientVersionLength;
        System.arraycopy(ServerParams.ExpectedClientVersion, 0, VersionCheckBytes, 2, clientVersionLength);
        VersionCheckBytes[2 + clientVersionLength] = updateURLLength;
        System.arraycopy(ServerParams.UpdateURL, 0, VersionCheckBytes, 2 + clientVersionLength + 1, updateURLLength);
    }

    public static byte[] ProhibitedLanguagePacket(byte opCode){ return new byte[]{opCode};}

    public static byte[] CharacterExistsPacket(){ return CharacterExistsPacket_Bytes;}

    public static byte[] MatchAlreadyCreatedPacket() {return MatchAlreadyCreated_Bytes;}

    public static byte[] MatchLimitReachedPacket() {return MatchLimitReached_Bytes;}

    public static byte[] LevelListPacket(){return GameServer.LevelList();}

    public static byte[] MatchIsFullPacket(){
        return MatchIsFull_Bytes;
    }
    private static int FillInitialMatchEntryBytes(MatchCharacter mc, byte[] toFill, byte matchType, byte sceneID,
                                                  byte teamID, byte matchID, int port, byte[] secretKey, long expiration,
                                                  byte levelRestriction){
        toFill[0] = Pregame_Send.MatchEntryPacket;
        toFill[1] = matchType;
        toFill[2] = sceneID;
        toFill[3] = mc.GetIDinMatch();
        toFill[4] = teamID;
        toFill[5] = matchID;
        toFill[6] = levelRestriction;
        ByteUtils.WriteIntAtIndex_LE(toFill, port, 7);
        System.arraycopy(secretKey, 0, toFill, 11, secretKey.length);
        System.arraycopy(ByteUtils.FloatToByteArray(mc.PC().GetMaxHP()), 0, toFill, 27, 4);
        System.arraycopy(ByteUtils.FloatToByteArray(mc.PC().GetMaxMana()), 0, toFill, 31, 4);
        toFill[35] = mc.PC().GetMaxStamina();
        ByteUtils.WriteLongAtIndex_LE(toFill, expiration, 36);
        return 44; // the next index;
    }
    public static byte[] DeathMatchEntryPacket(byte sceneID, byte teamID, MatchCharacter mc, int port, byte[] secretKey, byte matchID,
                                               byte matchType, long expiration, byte levelRestriction){
        DeathMatch dm = (DeathMatch)MatchManager.GetMatch(matchID);
        byte[] poolData = dm.GetPoolManager().GetPoolBiasData();
        byte[] shrineData = dm.ReportAllShrineHealth();
        byte[] toEncrypt = new byte[44 + shrineData.length + poolData.length];
        int nextIndex = FillInitialMatchEntryBytes(mc, toEncrypt, matchType, sceneID, teamID, matchID, port,
                secretKey, expiration, levelRestriction);
        System.arraycopy(shrineData, 0, toEncrypt, nextIndex, shrineData.length);
        nextIndex += shrineData.length;
        System.arraycopy(poolData, 0, toEncrypt, nextIndex, poolData.length);
        return toEncrypt;
    }

    public static byte[] CTFEntryPacket(byte sceneID, MatchCharacter mc, byte teamID, int port, byte[] secretKey, byte matchID,
                                        byte matchType, long expiration, byte levelRestriction){
        CaptureTheFlag ctf = (CaptureTheFlag) MatchManager.GetMatch(matchID);
        byte[] flagBytes = ctf.FlagsStatus();
        byte[] scores = ctf.GetScores();
        byte[] poolBytes = ctf.GetPoolManager().GetPoolBiasData();
        byte[] toEncrypt = new byte[44 + scores.length + 1 + flagBytes.length + poolBytes.length];
        int nextIndex = FillInitialMatchEntryBytes(mc, toEncrypt, matchType, sceneID, teamID, matchID, port,
                secretKey, expiration, levelRestriction);
        System.arraycopy(scores, 0, toEncrypt, nextIndex, 3);
        nextIndex += 3;
        toEncrypt[nextIndex] = (byte)flagBytes.length;
        nextIndex+=1;
        System.arraycopy(flagBytes, 0, toEncrypt, nextIndex, flagBytes.length);
        nextIndex += flagBytes.length;
        System.arraycopy(poolBytes, 0, toEncrypt, nextIndex, poolBytes.length);
        return toEncrypt;
    }

    public static byte[] FFAEntryPacket(byte sceneID, MatchCharacter mc, int port, byte[] secretKey, byte matchType, byte matchID,
                                        long expiration, byte levelRestriction){
        byte[] toEncrypt = new byte[44];
        FillInitialMatchEntryBytes(mc, toEncrypt, matchType, sceneID, MatchTeam.Neutral, matchID, port,
                secretKey, expiration, levelRestriction);
        return toEncrypt;
    }

    public static byte[] NameCheckResults(byte isUsed){
        return new byte[]{Pregame_Send.NameCheckResult, isUsed};
    }
    public static byte[] MatchDetailsPacket(Match match){
        return match.PlayersInMatch(Pregame_Send.MatchDetails);
    }

    public static byte[] CharacterDeletedPacket(int characterID) {
        byte[] toEncrypt = new byte[5];
        toEncrypt[0] = Pregame_Send.CharacterDeleted;
        ByteUtils.WriteIntAtIndex_LE(toEncrypt, characterID, 1);
        return toEncrypt;
    }

    public static byte[] MatchDataPacket(Collection<Match> matches){
        ArrayList<byte[]> matchData = new ArrayList<>();
        int totalSize = 2;
        byte matchCount = 0;
        for(Match match : matches){
            byte[] matchBytes = match.ToByteArray();
            totalSize += matchBytes.length;
            matchData.add(matchBytes);
            matchCount++;
        }
        byte[] toSend = new byte[totalSize];
        toSend[0] = Pregame_Send.MatchData;
        toSend[1] = matchCount;
        int index = 2;
        for (byte[] matchBytes : matchData){
            int length = matchBytes.length;
            System.arraycopy(matchBytes, 0, toSend, index, length);
            index += length;
        }
        return toSend;
    }

    public static byte[] LoginSucceededPacket(int accountID){
        byte[] characterBytes = Database.GetCharactersOfAccount(accountID); // this includes the name length as the first byte
        //Main.LogMessage("Character bytes retrieved: " + characterBytes.length);
        byte[] toSend;
        byte discordLength = (byte)ServerParams.DiscordBytes.length;

        if(characterBytes.length > 0){
            toSend = new byte[1 + 4 + 8 + 1 + 1 + 1 + discordLength + characterBytes.length];
            System.arraycopy(characterBytes, 0, toSend, 15 + 1 + discordLength, characterBytes.length);
        }
        else{
            toSend = new byte[1 + 4 + 8 + 1 + 1 + 1 + discordLength];
        }
        toSend[0] = Pregame_Send.LogInSucceeded;
        ByteUtils.WriteIntAtIndex_LE(toSend, accountID, 1);
        ByteUtils.WriteLongAtIndex_LE(toSend, System.currentTimeMillis(), 5);
        toSend[13] = ServerParams.TickInterval;
        toSend[14] = ServerParams.PollingFactor;
        toSend[15] = discordLength;
        System.arraycopy(ServerParams.DiscordBytes, 0, toSend, 16, discordLength);
        return toSend;
    }

    public static byte[] PotionSpawnPacket(byte potion, byte location){
        byte[] toSend = new byte[3];
        toSend[0] = InGame_Send.SpawnPotion;
        toSend[1] = potion;
        toSend[2] = location;
        return toSend;
    }

    public static byte[] PotionTakenPacket(byte takenBy, byte potion){
        byte[] toSend = new byte[3];
        toSend[0] = InGame_Send.PotionTaken;
        toSend[1] = takenBy;
        toSend[2] = potion;
        return toSend;
    }

    public static byte[] PotionDroppedPacket(byte droppedBy, byte dropped){
        byte[] toSend = new byte[3];
        toSend[0] = InGame_Send.PotionDropped;
        toSend[1] = droppedBy;
        toSend[2] = dropped;
        return toSend;
    }

    public static byte[] CharacterCreatedPacket(int characterID){
        PlayerCharacter newlyCreated = CharacterManager.GetCharacter(characterID);
        byte[] characterBytes = newlyCreated.GetCharacterBytes();
        byte[] toEncrypt = new byte[1 + characterBytes.length];
        toEncrypt[0] = Pregame_Send.CharacterCreated;
        System.arraycopy(characterBytes, 0, toEncrypt, 1, characterBytes.length);
        return toEncrypt;
    }

    public static byte[] RemovedFromServerPacket(byte reasonCode){
        return new byte[]{Pregame_Send.RemovedFromServer, reasonCode};
    }
    public static byte[] ExpLevelUpdatePacket(PlayerCharacter pc){
        byte[] toEncrypt = new byte[10];
        toEncrypt[0] = Pregame_Send.ExpLevelUpdate;
        ByteUtils.WriteIntAtIndex_LE(toEncrypt, pc.GetCharacterID(), 1);
        toEncrypt[5] = pc.GetCharacterLevel();
        ByteUtils.WriteIntAtIndex_LE(toEncrypt, pc.GetExperience(), 6);
        return toEncrypt;
    }
    public static byte[] OTPRequestPacket(int accountID, String email){
        byte[] emailBytes = ByteUtils.UTF8toBytes(email);
        byte[] toEncrypt = new byte[5 + 1 + emailBytes.length];
        toEncrypt[0] = Pregame_Send.OTPRequest;
        ByteUtils.WriteIntAtIndex_LE(toEncrypt, accountID, 1);
        toEncrypt[5] = (byte)emailBytes.length;
        System.arraycopy(emailBytes, 0, toEncrypt, 6, emailBytes.length);
        return toEncrypt;
    }
    public static byte[] ActivationResultPacket(byte result){
        return new byte[] {Pregame_Send.ActivationResult, result};
    }

    /////////////////////// IN-GAME PACKETS ////////////////////////
    private static final byte[] InactivityWarning_Bytes = new byte[]{InGame_Send.InactivityWarning};
    private static final byte[] PoolBiasFailure_Bytes = new byte[]{InGame_Send.PoolBiasFailure};
    private static final byte[] IGInactivityDisconnect_Bytes = new byte[]{InGame_Send.InactivityDisconnect};


    public static byte[] SpawnVFXonPlayerPacket( byte vfxCode, byte targetID){
        byte[] toEncrypt = new byte[]{InGame_Send.SpawnVFXonPlayer, vfxCode, targetID };
        return toEncrypt;
    }
    public static byte[] MatchEndedPacket(byte winner){
        byte[] toEncrypt = new byte[2];
        toEncrypt[0] = InGame_Send.MatchEnded;
        toEncrypt[1] = winner;
        return toEncrypt;
    }
    public static byte[] InactivityWarningPacket(){ return InactivityWarning_Bytes;}
    public static byte[] PoolBiasFailurePacket(){ return PoolBiasFailure_Bytes;}

    public static byte[] IGInactivityDisconnectPacket() { return IGInactivityDisconnect_Bytes;}

    public static byte[] SendToValhallaPacket(){
        byte[] toEncrypt = new byte[]{InGame_Send.SendToValhalla};
        return toEncrypt;
    }
    public static byte[] HitNotificationPacket(byte hitPlayerID, byte hitterID){
        byte[] toEncrypt = new byte[3];
        toEncrypt[0] = InGame_Send.HitNotification;
        toEncrypt[1] = hitPlayerID;
        toEncrypt[2] = hitterID;
        return toEncrypt;
    }
    public static byte[] CastPacket(byte[] decrypted, short castID){
        byte payloadLength = decrypted[4];
        int idxCastID = ControlCodes.CastPayloadStartIndex + payloadLength;
        byte[] toEncrypt = new byte[idxCastID + 2];
        System.arraycopy(decrypted, 0, toEncrypt, 0, idxCastID);
        ByteUtils.WriteShortAtIndex_LE(toEncrypt, castID, idxCastID);
        return toEncrypt;
    }
    public static byte[] TimedObjectDataPacket(byte opCode, ArrayList<byte[]> payload, int payloadSize){
        byte[] toEncrypt = new byte[1 + 1 + payloadSize];
        toEncrypt[0] = opCode;
        toEncrypt[1] = (byte)payload.size();
        int index = 2;
        for(byte[] payloadBytes : payload){
            System.arraycopy(payloadBytes,0, toEncrypt,index, payloadBytes.length);
            index += payloadBytes.length;
        }
        return toEncrypt;
    }
    public static byte[] EffectsCancellationPacket(byte subjectID,  byte[] cancelled){
        byte cancelSize = (byte)cancelled.length;
        byte[] toEncrypt = new byte[2 + 1 + cancelSize];
        toEncrypt[0] = InGame_Send.EffectsCancellation;
        toEncrypt[1] = subjectID;
        toEncrypt[2] = cancelSize;
        System.arraycopy(cancelled, 0, toEncrypt, 3, cancelSize);
        return toEncrypt;
    }

    public static byte[] ApplyEffectPacket(byte playerAppliedTo, byte applierID, byte effectCode, byte duration, byte degree){
        return new byte[]{InGame_Send.ApplyEffect, playerAppliedTo, applierID, effectCode, duration, degree};
    }

    public static byte[] PlayerTapped(byte playerID){
        return new byte[]{InGame_Send.PlayerTapped, playerID};
    }
    public static byte[] PlayerRevivedPacket(byte revivedID, byte reviverID, float hp){
        byte[] toEncrypt = new byte[7];
        toEncrypt[0] = InGame_Send.PlayerRevived;
        toEncrypt[1] = revivedID;
        toEncrypt[2] = reviverID;
        System.arraycopy(ByteUtils.FloatToByteArray(hp), 0, toEncrypt, 3, 4);
        return toEncrypt;
    }

    public static byte[] TimedObjectExpirationPacket(byte opCode, short objectID){
        byte[] toEncrypt = new byte[1 + 1 + 2];
        toEncrypt[0] = opCode;
        toEncrypt[1] = 1;
        ByteUtils.WriteShortAtIndex_LE(toEncrypt, objectID, 2);
        return toEncrypt;
    }

    @SuppressWarnings("unchecked")
    public static byte[] TimedObjectExpirationPacket(byte opCode, ArrayList objectIDs){
        byte numExpired = (byte)objectIDs.size();
        ArrayList<Short> expiredIDs = (ArrayList<Short>) objectIDs;
        byte[] toEncrypt = new byte[1 + 1 + (numExpired * 2)];
        toEncrypt[0] = opCode;
        toEncrypt[1] = numExpired;
        int index = 2;
        for(short objectID : expiredIDs){
            ByteUtils.WriteShortAtIndex_LE(toEncrypt, objectID, index);
            index += 2;
        }
        return toEncrypt;
    }
    public static byte[] ObjectStatusBytes(ArrayList<Byte> status){
        byte[] toEncrypt = new byte[1 + status.size()];
        toEncrypt[0] = InGame_Send.ObjectData;
        for(int i = 0; i < status.size(); i++){
            toEncrypt[i+1] = status.get(i);
        }
        return toEncrypt;
    }

    public static byte[] TeamChatPacket(byte[] messageBytes, byte sender, byte teamID){
        int messageLength = messageBytes.length;
        byte[] toEncrypt = new byte[1 + 1 + 1 + 4 + messageLength];
        toEncrypt[0] = InGame_Send.TeamMessage;
        toEncrypt[1] = sender;
        toEncrypt[2] = teamID;
        ByteUtils.WriteIntAtIndex_LE(toEncrypt, messageLength, 3);
        System.arraycopy(messageBytes, 0, toEncrypt, 7, messageLength);
        return toEncrypt;
    }

    public static byte[] RemovedFromMatchPacket(byte reasonCode){
        return new byte[]{InGame_Send.RemovedFromMatch, reasonCode};
    }

    public static byte[] HPandManaUpdatePacket(byte healthPct, byte manaPct){
        byte[] toEncrypt = new byte[3];
        toEncrypt[0] = InGame_Send.HPandManaUpdate;
        toEncrypt[1] = healthPct;
        toEncrypt[2] = manaPct;

        //System.arraycopy(ByteUtils.FloatToByteArray(health),0,toEncrypt,1,4);
        //System.arraycopy(ByteUtils.FloatToByteArray(mana),0,toEncrypt,5,4);
        return toEncrypt;
    }

    public static byte[] HPorManaorLeyUpdatePacket(byte packetID, byte pct){
        byte[] toEncrypt = new byte[2];
        toEncrypt[0] = packetID;
        toEncrypt[1] = pct;
        return toEncrypt;
    }

    public static byte[] PlayerDamagedPacket(byte playerID, byte damageSourceID, float newHP){

        return null;
    }

    public static byte[] PlayerKilledPacket(byte playerKilled, byte killerID){
        return new byte[]{InGame_Send.PlayerKilled, playerKilled, killerID};
    }

    public static byte[] FlagTakenPacket(byte flagID, byte playerID){
        return new byte[]{InGame_Send.FlagTaken, flagID, playerID};
    }

    public static byte[] FlagDroppedPacket(byte playerID, byte[] flagBytes, byte killer){
        byte[] toEncrypt = new byte[1 + 1 + 1 + flagBytes.length];
        toEncrypt[0] = InGame_Send.FlagDropped;
        toEncrypt[1] = playerID;
        toEncrypt[2] = killer;
        System.arraycopy(flagBytes, 0, toEncrypt, 3, flagBytes.length);
        return toEncrypt;
    }

    public static byte[] FlagReturnedPacket(byte flagReturned){
        return new byte[]{InGame_Send.FlagReturned, flagReturned};
    }

    public static byte[] FlagCapturedPacket(byte capturingTeam, byte flagCaptured, byte capturedBy, byte scoreCapturer,
                                            byte scoreCaptured)
    {
        return new byte[]{InGame_Send.FlagCaptured, capturingTeam, flagCaptured, capturedBy, scoreCapturer, scoreCaptured};
    }

    public static byte[] AllShrineHealthPacket(byte chaos, byte balance, byte order){
        return new byte[]{InGame_Send.AllShrineHealth, chaos, balance, order};
    }

    public static byte[] ShrineAdjustmentPacket(byte health, byte shrineID, byte adjusterID){
        return new byte[]{InGame_Send.ShrineAdjusted, shrineID, health, adjusterID};
    }
    public static byte[] ObjectStateChangePacket(byte objectID, byte state){
        return new byte[]{InGame_Send.ObjectStateChange, objectID, state};
    }

    public static byte[] ShrineFailurePacket(byte shrineID){
        return new byte[]{InGame_Send.ShrineFailure, shrineID};
    }

    public static byte[] PoolBiasPacket(byte poolID, byte bias, byte teamID, byte biaserID){
        return new byte[]{InGame_Send.PoolBiased, poolID, bias, teamID, biaserID};
    }

    public static byte[] PlayersLeftMatchPacket(ArrayList<MatchCharacter> departed){
        byte[] toEncrypt = new byte[2 + departed.size()];
        toEncrypt[0] = InGame_Send.PlayerLeftMatch;
        toEncrypt[1] = (byte)departed.size();
        int index = 2;
        for(MatchCharacter mc : departed){
            toEncrypt[index] = mc.GetIDinMatch();
            index++;
        }
        return toEncrypt;
    }

    public static byte[] PlayerLeftMatchPacket(byte playerID){
        return new byte[]{InGame_Send.PlayerLeftMatch, 1, playerID};
    }

    public static byte[] PlayerDataPacket(byte[] playerData, byte newToMatch){
        byte[] toEncrypt = new byte[playerData.length + 2];
        toEncrypt[0] = InGame_Send.PlayerData;
        System.arraycopy(playerData, 0, toEncrypt, 1, playerData.length);
        toEncrypt[toEncrypt.length-1] = newToMatch;
        return toEncrypt;
    }

    public static byte[] ExperienceUpdatePacket(float experience){
        byte[] toEncrypt = new byte[5];
        toEncrypt[0] = InGame_Send.ExperienceUpdate;
        byte[] expBytes = ByteUtils.FloatToByteArray(experience);
        System.arraycopy(expBytes, 0, toEncrypt, 1, 4);
        return toEncrypt;
    }

    public static byte[] SpellResistedPacket(byte targetID, byte casterID){
        byte[] toEncrypt = new byte[3];
        toEncrypt[0] = InGame_Send.SpellResisted;
        toEncrypt[1] = casterID;
        toEncrypt[2] = targetID;
        return toEncrypt;
    }

    public static byte[] ForceApplicationPacket(short castID, byte magnitude, byte duration){
        byte[] toEncrypt = new byte[5];
        toEncrypt[0] = InGame_Send.ApplyForce;
        toEncrypt[1] = magnitude;
        toEncrypt[2] = duration;
        ByteUtils.WriteShortAtIndex_LE(toEncrypt, castID, 3);
        return toEncrypt;
    }

    public static byte[] AllPlayersInMatch(ArrayList<byte[]> playerData, int dataLength){
        byte[] toEncrypt = new byte[2 + dataLength];
        toEncrypt[0] = InGame_Send.AllPlayerData;
        toEncrypt[1] = (byte)playerData.size();
        int index = 2;
        for(byte[] data : playerData){
            System.arraycopy(data, 0, toEncrypt, index, data.length);
            index += data.length;
        }
        return toEncrypt;
    }

    public static byte[] MaxCastPacket(byte castType){
        byte[] toEncrypt = new byte[2];
        toEncrypt[0] = InGame_Send.MaxCast;
        toEncrypt[1] = castType;
        return toEncrypt;
    }

    public static byte[] UsedPotionPacket(byte newHealthPct, byte newManaPct){
        byte[] toEncrypt = new byte[3];
        toEncrypt[0] = InGame_Send.UsedPotion;
        toEncrypt[1] = newHealthPct;
        toEncrypt[2] = newManaPct;
        return toEncrypt;
    }

    public static byte[] PingReply(){
        return PingReply;
    }

    /////////////////////// SHARED //////////////////////

    public static byte[] ExtractBytes(byte[] decrypted, int index, int length){
        byte[] toReturn = new byte[length];
        System.arraycopy(decrypted, index, toReturn, 0, length);
        return toReturn;
    }

    public static ArrayList<byte[]> ExtractBytes(byte[] decrypted, int firstIndex){
        ArrayList<byte[]> toReturn = new ArrayList<>();
        int index = firstIndex;
        byte[] lengths = new byte[firstIndex - 1];
        System.arraycopy(decrypted, 1,lengths,0,lengths.length);
        for(int i = 0; i < lengths.length; i++){
            byte[] toAdd = new byte[lengths[i]];
            System.arraycopy(decrypted, index, toAdd, 0, lengths[i]);
            index += lengths[i];
            toReturn.add(toAdd);
        }
        return toReturn;
    }
    public static byte[] MatchScoresPacket(byte opCode, byte[] scoreData){
        scoreData[0] = opCode;
        return scoreData;
    }
}
