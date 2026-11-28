namespace Magus
{

    public static class ControlCodes
    {
        public const byte Music_On = 1;
        public const byte Music_Off = 2;

        public const byte WallPlacement_Show = 1;
        public const byte WallPlacement_Hide = 2;

        public const byte AntiAliasing_Off = 1;
        public const byte AntiAliasing_FXAA = 2;
        public const byte AntiAliasing_SMAA = 3;
        public const byte AntiAliasing_TAA = 4;

        public const byte AAQuality_Low = 1;
        public const byte AAQuality_Medium = 2;
        public const byte AAQuality_High = 3;

        public const byte CastPayloadStartIndex = 5;

        public const byte CipherCode_None = 0;
        public const byte CipherCode_AESCBC = 1;
        public const byte CipherCode_AESGCM = 2;

        public const byte PlayerClass_Arcanist = 0;
        public const byte PlayerClass_Cleric = 1;
        public const byte PlayerClass_Magician = 2;
        public const byte PlayerClass_Mentalist = 3;

        public const byte EffectCode_Slow = 1;
        public const byte EffectCode_Freezing = 2;
        public const byte EffectCode_Burning = 3;
        public const byte EffectCode_Shocked = 4;
        public const byte EffectCode_Entangle = 5;
        public const byte EffectCode_FireShield = 6;
        public const byte EffectCode_IceShield = 7;
        public const byte EffectCode_ElectricShield = 8;
        public const byte EffectCode_EarthShield = 9;
        public const byte EffectCode_Bleeding = 10;
        public const byte EffectCode_Prayer = 11;
        public const byte EffectCode_Haste = 12;
        public const byte EffectCode_ViewTeam = 13;
        public const byte EffectCode_ViewAll = 14;
        public const byte EffectCode_Fly = 15;
        public const byte EffectCode_Leap = 16;
        public const byte EffectCode_Expulse = 17;

        public const byte Element_Fire = 1;
        public const byte Element_Ice = 2;
        public const byte Element_Earth = 3;
        public const byte Element_Electric = 4;
        public const byte Element_Light = 5;
        public const byte Element_Dark = 6;
        public const byte Element_Physical = 7;
        public const byte Element_Mana = 8;
        public const byte Element_Void = 9;

        public const byte JoinCode_None = 0;
        public const byte JoinCode_QuickMatch = 1;
        public const byte JoinCode_CharacterSwitch = 2;

        public const byte LevelRestriction_None = 1;
        public const byte LevelRestriction_OneToFive = 2;
        public const byte LevelRestriction_FiveToFifteen = 3;
        public const byte LevelRestriction_TenToTwenty = 4;
        public const byte LevelRestriction_TenToThirty = 5;

        public const byte SpellTypes_Projectile = 1;
        public const byte SpellTypes_Self = 2;
        public const byte SpellTypes_Summon = 3;
        public const byte SpellTypes_Bolt = 4;
        public const byte SpellTypes_PBAoE = 5;
        public const byte SpellTypes_SelfHeal = 6;
        public const byte SpellTypes_SelfResist = 7;
        public const byte SpellTypes_NonSolidWall = 8;
        public const byte SpellTypes_SolidWall = 9;
        public const byte SpellTypes_Resistable = 10;
        public const byte SpellTypes_Sigil = 11;
        public const byte SpellTypes_HarmfulSigil = 12;
        public const byte SpellTypes_HitScan = 13;

        public const byte SpellDiscipline_FireLaw = 0;
        public const byte SpellDiscipline_IceLaw = 1;
        public const byte SpellDiscipline_EarthLaw = 2;
        public const byte SpellDiscipline_Brilliance = 3;
        public const byte SpellDiscipline_Displacement = 4;
        public const byte SpellDiscipline_Psionics = 5;
        public const byte SpellDiscipline_Supplication = 6;
        public const byte SpellDiscipline_Healing = 7;
        public const byte SpellDiscipline_Smiting = 8;
        public const byte SpellDiscipline_ManaLaw = 9;
        public const byte SpellDiscipline_VoidLaw = 10;
        public const byte SpellDiscipline_Sigils = 11;
        public const byte SpellDiscipline_SpiritLaw = 12;
        public const byte SpellDiscipline_Barriers = 13;
        public const byte SpellDiscipline_Shielding = 14;

        public const byte MatchTypes_DeathMatch = 0;
        public const byte MatchTypes_FreeForAll = 1;
        public const byte MatchTypes_CaptureTheFlag = 2;

        public const byte MatchOptions_PrivateMatch = 6;

        public const byte SkillLevel_None = 0;
        public const byte SkillLevel_Basic = 1;
        public const byte SkillLevel_Expert = 2;
        public const byte SkillLevel_Master = 3;

        public const byte PlayerStats_Strength = 0; // affects jump height & resistance to camera shake
        public const byte PlayerStats_Dexterity = 1; // affects stamina
        public const byte PlayerStats_Constitution = 2; // Affects hP
        public const byte PlayerStats_Intellect = 3; // affects SP + mentalist effects
        public const byte PlayerStats_Charisma = 4; // affects SP + cleric effects
        public const byte PlayerStats_Wisdom = 5; // affects magician effects

        public const byte Potion_None = 0;
        public const byte Potion_Health = 1;
        public const byte Potion_Mana = 2;
        public const byte Potion_Rejuvenation = 3;

        public const byte VFX_None = 0;
        public const byte VFX_Banish = 1;
        public const byte VFX_Bleed = 2;
        public const byte VFX_Burn = 3;
        public const byte VFX_EarthShield = 4;
        public const byte VFX_ElectricShield = 5;
        public const byte VFX_Entangle = 6;
        public const byte VFX_FireShield = 7;
        public const byte VFX_Frozen = 8;
        public const byte VFX_Haste = 9;
        public const byte VFX_Heal = 10;
        public const byte VFX_IceShield = 11;
        public const byte VFX_Prayer = 12;
        public const byte VFX_Shock = 13;
        public const byte VFX_Slow = 14;
        public const byte VFX_Wrack = 15;
        public const byte VFX_Splash = 16;

        public const byte Shadows_Low = 1;
        public const byte Shadows_Medium = 2;
        public const byte Shadows_High = 3;

        public const byte ShadowType_Off = 1;
        public const byte ShadowType_Soft = 2;
        public const byte ShadowType_Hard = 3;

        public const byte MinimapLighting_Off = 1;
        public const byte MinimapLighting_On = 2;

        public const byte LitProjectiles_Off = 1;
        public const byte LitProjectiles_On = 2;

        public const byte Language_English = 1;
        public const byte Language_Spanish = 2;
        public const byte Language_Russian = 3;
    }

}