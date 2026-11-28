namespace Magus
{
    public class QuickSwitch
    {
        private int _characterID;
        private byte _matchID;
        private byte _teamID;
        public QuickSwitch(int characterID, byte matchID, byte teamID)
        {
            _characterID = characterID;
            _matchID = matchID;
            _teamID = teamID;
        }

        public int CharacterID
        {
            get { return _characterID; }
        }

        public byte MatchID
        {
            get { return _matchID; }
        }

        public byte TeamID
        {
            get { return _teamID; }
        }
    }
}
