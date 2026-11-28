using System.Collections;
using TMPro;
using Unity.VisualScripting;
using UnityEngine;
namespace Magus
{

    public class UIJoinMatch : ValidatableForm
    {
        public TeamPlayerList ChaosPlayerList;
        public TeamPlayerList BalancePlayerList;
        public TeamPlayerList OrderPlayerList;
        public TMP_Text MatchCreatorText;
        public TMP_Text MatchIDText;
        public TMP_Text MatchLevelText;
        public TMP_Text MatchTypeText;
        public TMP_Text MatchOptionsListing;
        public TMP_Text MatchLevelRestriction;
        private Team _selectedTeam;
        private ListedMatch _match;

        protected override void Awake()
        {
            _selectedTeam = Team.Neutral;
            ComponentRegister.UIJoinMatch = this;
        }
        // Start is called once before the first execution of Update after the MonoBehaviour is created
        void Start()
        {
            AssociateFormToButtons();
            object[] matchParams = SharedFunctions.Params;
            _match = (ListedMatch)matchParams[0];
            ChaosPlayerList.FillTeam((RemotePlayerData[])matchParams[1]);
            BalancePlayerList.FillTeam((RemotePlayerData[])matchParams[2]);
            OrderPlayerList.FillTeam((RemotePlayerData[])matchParams[3]);
            byte teamsAliveByte = (byte)matchParams[4];
            if (teamsAliveByte != 7)
            {
                BitArray ba = new BitArray(new byte[] { teamsAliveByte });
                if (!ba[0])
                {
                    ChaosPlayerList.gameObject.SetActive(false);
                }
                if (!ba[1])
                {
                    BalancePlayerList.gameObject.SetActive(false);
                }
                if (!ba[2])
                {
                    OrderPlayerList.gameObject.SetActive(false);
                }
            }
            MatchIDText.text = Language.BuildString(98, _match.MatchID.ToString());  //
            MatchLevelText.text = Language.BuildString(100, _match.SceneName);       //
            MatchCreatorText.text = Language.BuildString(99, _match.CreatorName);   //
            MatchTypeText.text = Language.BuildString(112, _match.MatchTypeString); //   
            MatchOptionsListing.text = MatchOption.BuildOptionsString(_match.MatchOptions);
            string restriction = "";
            switch (_match.LevelRestriction)
            {
                case ControlCodes.LevelRestriction_None:
                    restriction = Language.BuildIndexedString(472, 467);
                    break;
                case ControlCodes.LevelRestriction_OneToFive:
                    restriction = Language.BuildIndexedString(472, 468);
                    break;
                case ControlCodes.LevelRestriction_FiveToFifteen:
                    restriction = Language.BuildIndexedString(472, 469);
                    break;
                case ControlCodes.LevelRestriction_TenToTwenty:
                    restriction = Language.BuildIndexedString(472, 470);
                    break;
                case ControlCodes.LevelRestriction_TenToThirty:
                    restriction = Language.BuildIndexedString(472, 471);
                    break;
            }
            MatchLevelRestriction.text = restriction;
        }

        // Update is called once per frame
        protected override void Update()
        {
            base.Update();
            if (Input.GetKeyUp(KeyCode.PageDown))
            {
                ChaosPlayerList.DecrementStartIndex();
                BalancePlayerList.DecrementStartIndex();
                OrderPlayerList.DecrementStartIndex();
            }
            if (Input.GetKeyUp(KeyCode.PageUp))
            {
                ChaosPlayerList.IncrementStartIndex();
                BalancePlayerList.IncrementStartIndex();
                OrderPlayerList.IncrementStartIndex();
            }
        }
        private void JoinMatch()
        {
            if (ValidateForm())
            {
                if (PlayerAccount.SelectedCharacter.LevelEligible(_match.LevelRestriction))
                {
                    MatchParams.ExpirationTime = _match.Expiration;
                    if (MatchOption.IsOptionSet(_match.MatchOptions, ControlCodes.MatchOptions_PrivateMatch))
                    {
                        ComponentRegister.UIPrefabManager.InstantiateEnterMatchPasswordForm(_match.MatchID, (byte)_selectedTeam);
                    }
                    else
                    {
                        Game.SendPregameBytes(Pregame_Packets.JoinMatchPacket(_match.MatchID, (byte)_selectedTeam));
                    }
                }
                else
                {
                    Game.MessageBoxReference(473);
                }
            }
            else
            {
                Game.MessageBoxReference(83);
            }
        }
        protected override bool ValidateForm()
        {
            return _selectedTeam > Team.Neutral;
        }
        private void SelectTeam(Team team)
        {
            ChaosPlayerList.MarkSelected(team);
            BalancePlayerList.MarkSelected(team);
            OrderPlayerList.MarkSelected(team);
            _selectedTeam = team;
        }

        public override void ButtonPressed(ButtonType buttonType)
        {
            switch (buttonType)
            {
                case ButtonType.Cancel:
                    CloseForm();
                    break;
                case ButtonType.Submit:
                    JoinMatch();
                    break;
                case ButtonType.Misc0:
                    SelectTeam(Team.Chaos);
                    break;
                case ButtonType.Misc1:
                    SelectTeam(Team.Balance);
                    break;
                case ButtonType.Misc2:
                    SelectTeam(Team.Order);
                    break;
            }
        }
    }

}