using TMPro;
using UnityEngine;
namespace Magus
{

    public class UIIngameMenu : ValidatableForm
    {
        public TMP_Text MatchID;
        public TMP_Text MatchType;
        public TMP_Text Version;
        // Start is called once before the first execution of Update after the MonoBehaviour is created
        void Start()
        {
            AssociateFormToButtons();
            Cursor.visible = true;
            Cursor.lockState = CursorLockMode.Confined;
            MatchID.text = Language.BuildString(98, MatchParams.MatchID); //
            MatchType.text = Language.BuildString(112, SharedFunctions.MatchTypeString(MatchParams.MatchType)); //
            Version.text = Language.BuildString(458, Game.ClientVersion);
        }


        public override void ButtonPressed(ButtonType buttonType)
        {
            switch (buttonType)
            {
                case ButtonType.Misc0:
                    Game.MenuMode = false;
                    Cursor.visible = false;
                    CloseForm();
                    break;
                case ButtonType.Misc1:
                    ComponentRegister.UIPrefabManager.InstantiateKeyMapper();
                    break;
                case ButtonType.Misc2:
                    Game.SendInGameBytes(InGame_Packets.LeaveMatchPacket());
                    Match.LeaveMatch();
                    break;
                case ButtonType.Misc3:
                    Game.SendInGameBytes(InGame_Packets.QuitGamePacket());
                    Game.Quit();
                    break;
                case ButtonType.Misc4:
                    ComponentRegister.UIPrefabManager.InstantiateSpellSlotter();
                    break;
                case ButtonType.Misc5:
                    Debug.Log("Sending leaderboard request.");
                    Game.SendInGameBytes(InGame_Packets.LeaderboardPacket());
                    break;
                case ButtonType.Misc6:
                    ComponentRegister.UIPrefabManager.InstantiateUIGraphics();
                    break;
                case ButtonType.Misc7:
                    ComponentRegister.UIPrefabManager.InstantiateCharacterSwitcherForm();
                    break;
            }
        }
    }

}