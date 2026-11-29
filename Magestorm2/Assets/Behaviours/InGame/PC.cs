using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.SceneManagement;

namespace Magus
{
    public class PC : MonoBehaviour
    {
        public CharacterController CharacterController;
        public PlayerMovement PlayerMovement;
        public RayCaster DownwardCaster;
        public RayCaster ForwardCaster;
        public GameObject WallPlacement;

        private float _staminaRegen;
        private Camera _camera;

        private byte _class;
        private List<PeriodicAction> _actionList;

        private Dictionary<PlayerIndicator, HMLUpdater> _hml;
        private Dictionary<byte, LeyInfluencer> _activeInfluencers;
        private HMLUpdater _hp, _mana, _ley, _stamina;
        private PeriodicAction _joinRerequest;

        private float _coolDownRemaining = 0.0f;
        private float _maxLeyElapsed = 0.0f;
        private float _maxLeyDuration = 20.0f;
        private float _arcLeyUpdate;
        private byte _heldPotion;
        private byte _joinAttempts;
        private float _flagDropElapsed;
        public bool InValhalla = false;
        public HashSet<int> _inTriggers;
        public HashSet<int> _priorInTriggers;

        private Dictionary<byte, AppliedEffect> _effects;
        private SpellData _primarySpell, _secondarySpell;
        private DistanceSorter _distanceSorter;
        public void Awake()
        {
            if (!Game.Running)
            {
                SceneManager.LoadScene("Pregame");
            }
            else
            {
                _arcLeyUpdate = Game.TickInterval * 100;
                ComponentRegister.PC = this;
                _distanceSorter = new DistanceSorter(transform, false);
                _effects = new Dictionary<byte, AppliedEffect>();
                _inTriggers = new HashSet<int>();
                _priorInTriggers = new HashSet<int>();
                _activeInfluencers = new Dictionary<byte, LeyInfluencer>();
                PlayerMovement.SetPC(this);
                _staminaRegen = MatchParams.MaxStamina / 1.67f;
                _hml = new Dictionary<PlayerIndicator, HMLUpdater>();
                _class = PlayerAccount.SelectedCharacter.CharacterClass;
                _actionList = new List<PeriodicAction>();
                new PeriodicAction(Game.TickInterval, UpdateIndicators, _actionList);
                new PeriodicAction(Game.TickInterval * 100, CountdownVectors, _actionList);

            }
        }
        public void ShowWallPlacement(bool placement)
        {
            WallPlacement.SetActive(placement);
        }
        public void PickedUpPotion(byte potionID)
        {
            _heldPotion = potionID;
            Game.ConsumableDisplay.DisplayConsumable(potionID);
            Game.PCAvatar.PlayAudioClip(Game.Clips.SFXPickUpItem);
        }
        public bool InManaPool
        {
            get; set;
        }
        private void ArcLey()
        {
            if (InManaPool)
            {
                float newLey = _ley.AdjustValue(0.05f);
                if (newLey >= 1.0f)
                {
                    _maxLeyElapsed = 0.0f;
                }
            }
            else
            {
                if (_ley.Value >= 1.0f)
                {
                    _maxLeyElapsed += _arcLeyUpdate;
                    if (_maxLeyElapsed >= _maxLeyDuration)
                    {
                        _ley.AdjustValue(-0.05f);
                        _maxLeyElapsed = 0;
                    }
                }
                else
                {
                    _ley.AdjustValue(-0.05f);
                }
            }
            Debug.Log("Arc New Ley: " + _ley.Value + ". IMP: " + InManaPool);
        }
        public bool HitScanCheck(SpellData spellReference, ref Vector3 pointHit)
        {
            RaycastHit hitInfo;
            bool toReturn = SharedFunctions.AdvanceSphereCast(Camera.main.transform, spellReference.Range, LayerManager.ProjectileImpactMask, 0.25f, out hitInfo);
            if (toReturn)
            {
                pointHit = hitInfo.point;
            }
            return toReturn;
        }
        private void CountdownVectors()
        {
            Match.CountdownVectors();
        }
        public void Start()
        {
            _hp = new HMLUpdater(0.1f, MatchParams.MaxHP, PlayerIndicator.Health, _hml);
            _mana = new HMLUpdater(0.1f, MatchParams.MaxMana, PlayerIndicator.Mana, _hml);
            _ley = new HMLUpdater(0.1f, 1.0f, PlayerIndicator.Ley, _hml);
            _stamina = new HMLUpdater(0.1f, MatchParams.MaxStamina, PlayerIndicator.Stamina, _hml);
            _camera = Camera.main;
            _camera.transform.localEulerAngles = Vector3.zero;
            if (_class == ControlCodes.PlayerClass_Arcanist)
            {
                new PeriodicAction(_arcLeyUpdate, ArcLey, _actionList);
            }
            else
            {
                if (MatchParams.IsFFA || _class == ControlCodes.PlayerClass_Mentalist)
                {
                    _ley.UpdateValue(0.6f);
                }
                else
                {
                    new PeriodicAction(Game.TickInterval * 100, ComputeLey, _actionList);
                }
            }
            if (!MatchParams.JoinedMatch)
            {
                _joinRerequest = new PeriodicAction(0.25f, AttemptJoin, null);
            }
            GameSettings.ApplyAntiAliasQualitySetting();
            GameSettings.ApplyAntiAliasModeSetting();
        }
        private void AttemptJoin()
        {
            if (_joinAttempts < 12)
            {
                Game.SendJoinMatchPacket();
                _joinAttempts++;
            }
            else
            {
                Game.SendInGameBytes(InGame_Packets.LeaveMatchPacket());
                Match.LeaveMatch();
            }
        }
        public void ApplyEffect(AppliedEffect effect)
        {
            byte effectCode = effect.EffectCode;
            if (_effects.ContainsKey(effectCode))
            {
                AppliedEffect toCancel = _effects[effectCode];
            }
        }
        public void FixedUpdate()
        {
            if (_priorInTriggers.Count > 0 || _inTriggers.Count > 0)
            {
                List<int> exited = new List<int>();
                foreach (int id in _priorInTriggers)
                {
                    if (!_inTriggers.Contains(id))
                    {
                        exited.Add(id);
                    }
                }
                _priorInTriggers.Clear();
                foreach (int id in _inTriggers)
                {
                    _priorInTriggers.Add(id);
                }
                _inTriggers.Clear();
                foreach (int id in exited)
                {
                    ITrigger exitedTrigger = null;
                    if (TriggerManager.GetTrigger(id, ref exitedTrigger))
                    {
                        if (exitedTrigger.HasEntered() && !exitedTrigger.HasExited())
                        {
                            exitedTrigger.ExitAction();
                        }
                    }
                }
            }
        }
        public void Update()
        {
            if (Game.Disconnected)
            {
                return;
            }
            if (!MatchParams.JoinedMatch)
            {
                _joinRerequest.ProcessAction(Time.deltaTime);
                Debug.Log("Re-requesting to Join Match");
            }
            else
            {
                if (MatchParams.IsCTF)
                {
                    if (Game.PCAvatar.HeldFlag != Team.Neutral && InputControls.DropFlag)
                    {
                        Game.SendInGameBytes(InGame_Packets.DropFlagPacket());
                    }
                    if (FlagManager.FlagJustDropped)
                    {
                        _flagDropElapsed += Time.deltaTime;
                        if (_flagDropElapsed > 5.0f)
                        {
                            _flagDropElapsed = 0;
                            FlagManager.FlagJustDropped = false;
                        }
                    }
                }
                if (InputControls.UsePotion)
                {
                    if (_heldPotion != 0)
                    {
                        Game.SendInGameBytes(InGame_Packets.UsePotionPacket());
                    }
                }
                if (InputControls.Action)
                {
                    if (Game.PCAvatar.IsAlive)
                    {
                        Activate();
                    }
                    else
                    {
                        Tap();
                    }
                }
                CheckSpellSlot();
                if (_coolDownRemaining <= 0 &&
                    !InValhalla &&
                    Game.PCAvatar.IsAlive &&
                    !ComponentRegister.PlayerMovement.PMD.IsRunning &&
                    !ComponentRegister.PlayerMovement.PMD.IsCrouched)
                {
                    CheckCast();
                }
                else
                {
                    _coolDownRemaining -= Time.deltaTime;
                }
                PeriodicAction.PerformActions(Time.deltaTime, _actionList);
            }
            MenuCheck();
        }
        private void CheckCast()
        {
            SpellData toCast = null;
            if (InputControls.ShootPrimary)
            {
                toCast = _primarySpell;
            }
            else if (InputControls.ShootSecondary)
            {
                toCast = _secondarySpell;
            }
            if (toCast != null)
            {
                toCast.CastSpell();
                _coolDownRemaining = 0.5f;
            }
        }

        private void CheckSpellSlot()
        {
            byte spellID = InputControls.GetSlottedSpellID();
            if (spellID > 0)
            {
                SpellData spellData = null;
                if (Game.ActiveSpellManager.GetSpell(spellID, ref spellData))
                {
                    _primarySpell = spellData;
                    ComponentRegister.SpellPanel.UpdatePrimaryReference(spellData.SpellNameReference);
                    CheckWallPlacement();
                }
            }
            else
            {
                if (InputControls.SetSecondary)
                {
                    if (_primarySpell != null)
                    {
                        _secondarySpell = _primarySpell;
                        ComponentRegister.SpellPanel.UpdateSecondaryReference(_secondarySpell.SpellNameReference);
                        CheckWallPlacement();
                    }
                }
            }
        }
        private void CheckWallPlacement()
        {
            bool secondaryShow = false;
            bool primaryShow = false;
            if(_primarySpell != null)
            {
                primaryShow = _primarySpell.IsWallType;
            }
            if (_secondarySpell != null)
            {
                secondaryShow = _secondarySpell.IsWallType;
            }
            ComponentRegister.PC.ShowWallPlacement((primaryShow || secondaryShow) 
                && GameSettings.GetSettingValue(SettingKey.WallPlacement) == ControlCodes.WallPlacement_Show);
        }
        private void Tap()
        {
            Debug.Log("Sending tap packet.");
            Game.SendInGameBytes(InGame_Packets.TapPacket());
        }
        public byte CharacterClass
        {
            get
            {
                return _class;
            }
        }

        private void UpdateIndicators()
        {
            foreach (HMLUpdater updater in _hml.Values)
            {
                if (updater.UpdateNeeded)
                {
                    updater.UpdateIndication();
                }
            }
        }
        public void RestoreHPandMana()
        {
            Debug.Log("Player's HP and Mana Restored");
            _hp.UpdateValue(MatchParams.MaxHP);
            _mana.UpdateValue(MatchParams.MaxMana);
        }
        private void ComputeLey()
        {
            //Debug.Log("COMPUTING LEY, INFLUENCER COUNT: " + _activeInfluencers.Count);
            float newLey = ComponentRegister.PC.CharacterClass == ControlCodes.PlayerClass_Cleric ? 0.35f : 0.1f;

            foreach (LeyInfluencer influence in _activeInfluencers.Values)
            {
                if (influence != null)
                {
                    newLey += influence.GetLeyContribution();
                }
            }
            newLey = (float)Math.Round(newLey, 2);
            if (newLey > 1.0f)
            {
                newLey = 1.0f;
            }
            else if (newLey < 0.1f)
            {
                newLey = 0.1f;
            }
            if (newLey != _ley.Value)
            {
                Game.SendInGameBytes(InGame_Packets.UpdateLeyPacket(newLey));
                _ley.UpdateValue(newLey);
            }
        }


        private void MenuCheck()
        {
            if (InputControls.InGameMenu && !Game.ControlMode)
            {
                if (!Game.MenuMode)
                {
                    ComponentRegister.UIPrefabManager.InstantiateInGameMenu();
                }
                else
                {
                    ComponentRegister.UIPrefabManager.PopFromStack();
                }
                Game.MenuMode = !Game.MenuMode;
                Debug.Log("Menu Mode? " + Game.MenuMode);
            }
        }


        public void OnTriggerEnter(Collider other)
        {
            if (Game.PCAvatar != null && Game.PCAvatar.IsAlive)
            {
                ITrigger toProcess = null;
                if (ObtainTrigger(other, ref toProcess))
                {
                    toProcess.EnterAction();
                }
            }

        }
        public void OnTriggerStay(Collider other)
        {
            ITrigger toProcess = null;
            if (ObtainTrigger(other, ref toProcess))
            {
                int triggerID = toProcess.GetTriggerID();
                if (triggerID != -1)
                {
                    _inTriggers.Add(triggerID);
                }

            }
        }
        private bool ObtainTrigger(Collider other, ref ITrigger trigger)
        {
            trigger = other.GetComponent<ITrigger>();
            return trigger != null;
        }
        private void HPAdjustment(byte pct)
        {
            float oldpct = _hp.PercentOfMax();
            _hp.AdjustPct(pct);
            float newpct = _hp.PercentOfMax();
            if (oldpct - newpct > 0.25 && newpct > 0)
            {
                Game.PCAvatar.PlayGrunt();
                ComponentRegister.DamagePanel.Show(true);
            }
        }
        public void HPandManaUpdate(byte[] decrypted)
        {
            HPAdjustment(decrypted[1]);
            _mana.AdjustPct(decrypted[2]);
            //_hp.UpdateValue(BitConverter.ToSingle(decrypted, 1));
            //_mana.UpdateValue(BitConverter.ToSingle(decrypted, 5));
        }
        public void HPorManaorLeyUpdate(byte[] decrypted)
        {
            byte pct = decrypted[1];
            switch (decrypted[0])
            {
                case InGame_Receive.HPUpdate:
                    HPAdjustment(pct);
                    break;
                case InGame_Receive.ManaUpdate:
                    _mana.AdjustPct(pct);
                    break;
                case InGame_Receive.LeyUpdate:
                    _ley.AdjustPct(pct);
                    break;
            }
        }
        private void Activate()
        {
            RaycastHit hitInfo;
            if (RayCaster.CameraCastForward(LayerManager.InteractableMask, 2.0f, out hitInfo))
            {
                Debug.Log(hitInfo.collider.name);
                hitInfo.collider.gameObject.GetComponent<ActivateableObject>().StateChangeRequest();
            }
        }
        public byte[] Summon(byte spellID)
        {
            List<Avatar> deadTeammates = Match.DeadAvatars;
            if (deadTeammates.Count > 0)
            {
                Debug.Log(deadTeammates.Count + " dead teammates.");
                deadTeammates.Sort(_distanceSorter);
                return InGame_Packets.SummonPacket(spellID, deadTeammates[0].PlayerID);
            }
            else
            {
                Debug.Log("No dead teammates.");
            }
            return null;
        }
        public void RegisterLeyInfluencer(byte id, LeyInfluencer influencer)
        {
            if (!_activeInfluencers.ContainsKey(id))
            {
                _activeInfluencers.Add(id, influencer);
            }
        }

        public void DeregisterLeyInfluencer(byte id)
        {
            if (_activeInfluencers.ContainsKey(id))
            {
                _activeInfluencers.Remove(id);
            }
        }
        public float CurrentMana
        {
            get
            {
                return _mana.Value;
            }
        }
        public float CurrentStamina
        {
            get
            {
                return _stamina.Value;
            }
        }
        public void UpdateHPPct(byte pct)
        {
            _hp.AdjustPct(pct);
        }
        public void UpdateManaPct(byte pct)
        {
            _mana.AdjustPct(pct);
        }
        public void UpdateHP(float value)
        {
            _hp.UpdateValue(value);
            if (value <= 0)
            {
                _activeInfluencers.Clear();
            }
        }
        public void UseStamina(float amount)
        {
            _stamina.UpdateValue(_stamina.Value - amount * Game.SFAdjustment);
        }
        public void RegenStamina(float deltaTime, bool moving)
        {
            if (_stamina.IsLessThanMax)
            {
                float regen = moving ? _staminaRegen / 2.0f : _staminaRegen;
                _stamina.UpdateValue(_stamina.Value + (deltaTime * regen * Game.SFAdjustment));
            }
        }
        public void UpdatePosition(Vector3 position)
        {
            ComponentRegister.PlayerController.enabled = false;
            transform.position = position;
            ComponentRegister.PlayerController.enabled = true;
        }
        public void ApplyPositionDelta(Vector3 delta)
        {
            Vector3 newPosition = transform.position + delta;
            UpdatePosition(newPosition);
        }
    }

}
