using UnityEngine;

namespace Magus
{
    public class UICharacterSwitch : ValidatableForm
    {
        public MiniCharacterCard[] Cards;

        private void Start()
        {
            AssociateFormToButtons();
            int index = 0;
            foreach(PlayerCharacter character in PlayerAccount.GetCharacterList())
            {
                if(character.CharacterID != PlayerAccount.SelectedCharacter.CharacterID)
                {
                    if (character.LevelEligible(MatchParams.LevelRestriction))
                    {
                        Cards[index].Populate(character);
                        index++;
                    }
                }
            }
            for(int i = index; i < Cards.Length; i++)
            {
                Cards[index].gameObject.SetActive(false);
            }
        }

        public override void ButtonPressed(ButtonType buttonType)
        {
            switch (buttonType)
            {
                case ButtonType.Cancel:
                    CloseForm();
                    break;
                default:
                    MiniCharacterCard cardPressed = _buttonTable[buttonType].GetComponent<MiniCharacterCard>();
                    Debug.Log(cardPressed.Name + ", " + cardPressed.CharacterID);
                    Game.QuickSwitch = new QuickSwitch(cardPressed.CharacterID, MatchParams.MatchID, MatchParams.MatchTeamID);
                    Game.SendInGameBytes(InGame_Packets.LeaveMatchPacket());
                    PlayerAccount.SelectedCharacter = cardPressed.Character;
                    Match.LeaveMatch();
                    break;
            }
        }
    }
}
