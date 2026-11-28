using UnityEngine;
namespace Magus
{

    public enum Footstep
    {
        Stone,
        Wood,
        Grass,
        Dirt,
        Water
    }
    public enum Woosh
    {
        None,
        HeavyFast,
        HeavyMedium,
        HeavySlow,
        NormalFast,
        NormalMedium,
        NormalSlow
    }
    public enum VFXDirection
    {
        NA,
        Up,
        Down
    }
    public enum TeamSelectionCode
    {
        All = 0,
        Friendly = 1,
        Enemy = 2
    }

    public class Postures
    {
        public const byte Standing = 0,
            Crouched = 1,
            Airborne = 2,
            Jump = 3;
    }
    public class AnimationKeys
    {
        public const byte Idle_Standing = 0,
            Idle_Crouching = 1,
            Walk_Forward = 2,
            Walk_Backward = 3,
            Run = 4,
            Jump = 5,
            CrouchWalk_Forward = 6,
            CrouchWalk_Backward = 7,
            Airborne = 8,
            None = 99;
    }


    public enum TriggerType : byte
    {
        ManaPool = 0,
        Shrine = 1,
        LeyInfluencer = 2
    }

    public enum PlayerIndicator : byte
    {
        Health = 0,
        Mana = 1,
        Ley = 2,
        Stamina = 3
    }
    public enum Team : byte
    {
        Neutral = 0,
        Chaos = 1,
        Balance = 2,
        Order = 3
    }

    public enum FormResult : byte
    {
        Pending = 0,
        Yes = 1,
        No = 2
    }

    public enum SettingKey : byte
    {
        Shadows = 1,
        ShadowType = 2,
        MinimapLighting = 3,
        LitProjectiles = 4,
        AAMode = 5,
        AAQuality = 6,
        Language = 7,
        WallPlacement = 8,
        Music = 9
    }


}

