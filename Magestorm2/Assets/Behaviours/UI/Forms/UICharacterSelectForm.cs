using NUnit.Framework;
using System.Collections.Generic;
using UnityEngine;
namespace Magus
{

    public class UICharacterSelectForm : ValidatableForm
    {
        public UICharacterCard[] CharacterCards;
        public RenderTexture[] RenderTextures;
        private bool _qmJoin;
        protected override void Awake()
        {
            base.Awake();
            Game.LoggedIn = true;
            for (int i = 0; i < CharacterCards.Length; i++)
            {
                CharacterCards[i].SetOwningForm(this, RenderTextures[i]);
            }
            RefreshCards();
            ReselectExisting();
            Cursor.visible = true;
            Cursor.lockState = CursorLockMode.None;
        }
        private void ReselectExisting()
        {
            if (PlayerAccount.SelectedCharacter != null)
            {
                int charID = PlayerAccount.SelectedCharacter.CharacterID;
                foreach (UICharacterCard card in CharacterCards)
                {
                    if (card.Populated)
                    {
                        if (charID == card.CharacterID())
                        {
                            card.MarkSelected(true);
                            return;
                        }
                    }
                }
                PlayerAccount.SelectedCharacter = null;
            }
        }
        public void RefreshCards()
        {
            List<PlayerCharacter> characterList = PlayerAccount.GetCharacterList();
            int cardIndex = 0;
            foreach (PlayerCharacter character in characterList)
            {
                CharacterCards[cardIndex].Populate(character);
                cardIndex++;
            }
            while (cardIndex < CharacterCards.Length)
            {
                CharacterCards[cardIndex].ActivatePanel(true);
                cardIndex++;
            }
            PlayerAccount.UpdatesMade = false;
        }
        // Start is called once before the first execution of Update after the MonoBehaviour is created
        void Start()
        {
            AssociateFormToButtons();
            //InputControls.Init();
            if (MatchParams.ReturningFromMatch && Game.QuickSwitch == null)
            {
                Game.SendPregameBytes(Pregame_Packets.MatchScoreRequestPacket());
            }
            else if(Game.QuickSwitch != null)
            {
                QuickSwitch quickSwitch = Game.QuickSwitch;
                Game.QuickSwitch = null;
                MatchParams.MatchID = quickSwitch.MatchID;
                Game.SendPregameBytes(Pregame_Packets.SubscribeToMatchesPacket(ControlCodes.JoinCode_CharacterSwitch, quickSwitch.TeamID));
            }
        }

        // Update is called once per frame
        void Update()
        {
            if (PlayerAccount.UpdatesMade)
            {
                RefreshCards();
                DeselectCards();
            }
        }
        private void DeselectCards()
        {
            foreach (UICharacterCard card in CharacterCards)
            {
                card.MarkSelected(false);
            }
        }
        public void CardSelected(UICharacterCard selected)
        {
            DeselectCards();
            selected.MarkSelected(true);
        }
        protected override void PassedValidation()
        {
            Game.SendPregameBytes(Pregame_Packets.SubscribeToMatchesPacket(
                _qmJoin ? ControlCodes.JoinCode_QuickMatch : ControlCodes.JoinCode_None, 0));
        }
        protected override bool ValidateForm()
        {
            return PlayerAccount.SelectedCharacter != null;
        }
        public override void ButtonPressed(ButtonType buttonType)
        {
            switch (buttonType)
            {
                case ButtonType.Delete:
                    if (ValidateForm())
                    {
                        Game.YesNo(Language.BuildString(50, PlayerAccount.SelectedCharacter.CharacterName), this);
                    }
                    break;
                case ButtonType.Cancel:
                    Game.LoggedIn = false;
                    CloseForm();
                    break;
                case ButtonType.Submit:
                    if (ValidateForm())
                    {
                        _qmJoin = false;
                        PassedValidation();
                    }
                    else
                    {
                        Game.MessageBox(Language.GetBaseString(36)); //
                    }
                    break;
                case ButtonType.Edit:
                    ComponentRegister.UIPrefabManager.InstantiateKeyMapper();
                    break;
                case ButtonType.Misc0:
                    ComponentRegister.UIPrefabManager.InstantiateSpellInfo();
                    break;
                case ButtonType.Misc1:
                    if (ValidateForm())
                    {
                        _qmJoin = true;
                        PassedValidation();
                    }
                    else
                    {
                        Game.MessageBox(Language.GetBaseString(36)); //
                    }
                    break;
                case ButtonType.Misc2:
                    if (ValidateForm())
                    {
                        ComponentRegister.UIPrefabManager.InstantiateCharacterEditor(PlayerAccount.SelectedCharacter);
                    }
                    else
                    {
                        Game.MessageBox(Language.GetBaseString(36));
                    }
                    break;
                case ButtonType.Misc3:
                    ComponentRegister.UIPrefabManager.InstantiateUIGraphics();
                    break;
            }
        }
        public override void SetResult(FormResult result)
        {
            if (result == FormResult.Yes)
            {
                Game.SendPregameBytes(Pregame_Packets.DeleteCharacterPacket(PlayerAccount.SelectedCharacter.CharacterID));
            }
        }
        public override void CloseForm()
        {
            Game.SendPregameBytes(Pregame_Packets.LogOutPacket());
            base.CloseForm();
        }
    }

}