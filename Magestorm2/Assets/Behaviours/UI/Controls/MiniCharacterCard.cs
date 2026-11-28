using TMPro;
using UnityEngine;

namespace Magus
{
    public class MiniCharacterCard : FormButton
    {
        public TMP_Text CharacterName;
        public TMP_Text LevelClassString;
        private int _characterID;
        private string _characterName;
        private PlayerCharacter _pc;
        public void Populate(PlayerCharacter character)
        {
            _characterName = character.CharacterName;
            CharacterName.text = _characterName;
            LevelClassString.text = Language.BuildString(465, character.CharacterLevel, character.CharacterClassString);
            _characterID = character.CharacterID;
            _pc = character;
        }

        public PlayerCharacter Character
        {
            get { return _pc; }
        }
        public int CharacterID
        {
            get { return _characterID; }
        }

        public string Name
        {
            get { return _characterName; }
        }
    }
}
