using JetBrains.Annotations;
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Text;
using UnityEngine;
namespace Magus
{

    public class PlayerCharacter
    {
        private int _characterID, _experience;
        private string _characterName;
        private byte _characterClass;
        private byte _characterLevel;
        private byte[] _characterNameBytes;
        private byte[] _appearanceBytes;
        private byte[] _statBytes;
        private byte[] _idBytes;
        private byte[] _slottedSpells;
        private CharacterClassData _classData;
        private Dictionary<byte, byte> _skills;
        public PlayerCharacter(int characterID, string characterName, byte characterClass, byte characterLevel, byte[] statBytes, byte[] appearanceBytes, byte[] slots, int skills, int experience)
        {
            _skills = new Dictionary<byte, byte>();
            _slottedSpells = slots;
            _characterID = characterID;
            _characterName = characterName;
            _characterClass = characterClass;
            _classData = Game.ActiveCharacterClassManager.GetCharacterClassData(characterClass);
            _characterLevel = characterLevel;
            _characterNameBytes = Encoding.UTF8.GetBytes(characterName);
            _statBytes = statBytes;
            _appearanceBytes = appearanceBytes;
            _idBytes = BitConverter.GetBytes(characterID);
            _experience = experience;
            UpdateSkillsTable(skills);
        }

        public bool LevelEligible(byte restrictionCode)
        {
            switch (restrictionCode)
            {
                case ControlCodes.LevelRestriction_None:
                    return true; 
                case ControlCodes.LevelRestriction_OneToFive:
                    if (_characterLevel <= 5)
                    {
                        return true;
                    }
                    break;
                case ControlCodes.LevelRestriction_FiveToFifteen:
                    if (_characterLevel >= 5 && _characterLevel <= 15)
                    {
                        return true;
                    }
                    break;
                case ControlCodes.LevelRestriction_TenToTwenty:
                    if (_characterLevel >= 10 && _characterLevel <= 20)
                    {
                        return true;
                    }
                    break;
                case ControlCodes.LevelRestriction_TenToThirty:
                    if (_characterLevel >= 10 && _characterLevel <= 30)
                    {
                        return true;
                    }
                    break;
            }
            return false;
        }
        public byte GetSlottedSpell(int index)
        {
            if (index <= _slottedSpells.Length - 1)
            {
                return _slottedSpells[index];
            }
            else
            {
                return 0;
            }
        }
        public byte[] SlottedSpells
        {
            get
            {
                return _slottedSpells;
            }
        }
        public void SetLevel(byte level)
        {
            _characterLevel = level;
        }
        public void SetExperience(int exp)
        {
            _experience = exp;
        }
        public int GetExperience()
        {
            return _experience;
        }
        public void UpdateSlottedSpells(byte[] decrypted, int offset)
        {
            for (int i = 0; i < _slottedSpells.Length; i++)
            {
                _slottedSpells[i] = decrypted[offset + i];
            }
        }
        public byte GetSkillLevel(byte discipline)
        {
            if (_skills.ContainsKey(discipline))
            {
                return _skills[discipline];
            }
            return 0;
        }
        public byte[] StatBytes
        {
            get { return _statBytes; }
        }
        public byte[] IDBytes
        {
            get { return _idBytes; }
        }
        public byte[] AppearanceBytes
        {
            get
            {
                return _appearanceBytes;
            }
            set
            {
                _appearanceBytes = value;
            }
        }
        public byte[] CharacterNameBytes { get { return _characterNameBytes; } }
        public int CharacterID { get { return _characterID; } }
        public string CharacterName { get { return _characterName; } }
        public byte CharacterClass { get { return _characterClass; } }
        public byte CharacterLevel { get { return _characterLevel; } }
        public string CharacterClassString
        {
            get { return _classData.CharacterClassName; }
        }
        public int ClassnameReference
        {
            get { return _classData.NameRef; }
        }
        public Dictionary<byte, byte> DisciplineTable
        {
            get { return _skills; }
        }

        public byte GetStat(byte stat)
        {
            return _statBytes[stat];
        }
        public float GetMaxHP()
        {
            float multiplier = Game.ActiveCharacterClassManager.GetCharacterClassData(_characterClass).HPMultiplier;
            float toReturn = (CharacterLevel * (GetStat(ControlCodes.PlayerStats_Constitution) / 20.0f) * multiplier * 1.579f) + 10;
            return Mathf.Round(toReturn);
        }
        public float GetMaxMana()
        {
            float manaMultiplier = 1 + ((_classData.ManaStatCode - 10) * 0.05f);
            return ((_characterLevel * 4) + 10) * manaMultiplier;
        }
        public void UpdateSkillsTable(int skills)
        {
            bool[] skillArray = new bool[32];
            int id = 0;
            string binary = "";
            //Debug.Log("Skills base 10: " + skills);
            while (skills != 0)
            {
                bool result = skills % 2 != 0;
                skillArray[id] = result;
                skills = skills / 2;
                binary = (result ? "1" : "0") + binary;
                id++;
            }
            //Debug.Log("Skills base 2: " + binary +", length = " + binary.Length);
            _skills.Clear();
            foreach (byte discipline in Game.ActiveCharacterClassManager.GetDisciplineCodesOfClass(_characterClass))
            {
                int skillIndex = ((byte)discipline) * 2;
                bool lsb = skillArray[skillIndex];
                bool msb = skillArray[skillIndex + 1];
                byte value;
                if (!msb && !lsb)    // 00
                {
                    value = 0;
                }
                else if (!msb)      // 01
                {
                    value = 1;
                }
                else if (!lsb)      // 10
                {
                    value = 2;
                }
                else                // 11
                {
                    value = 3;
                }
                //Debug.Log("Adding skill " + (byte)discipline + ": " + value);
                _skills.Add(discipline, value);
            }
        }
    }

}