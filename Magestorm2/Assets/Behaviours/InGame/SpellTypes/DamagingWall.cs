using UnityEngine;
namespace Magus
{

    public class DamagingWall : NonSolidWall
    {
        protected PeriodicAction _damageTick;
        protected float _interval;
        protected override void Awake()
        {
            base.Awake();
            _damageTick = new PeriodicAction(Game.TickInterval * 100, DamageTick, null);
        }
        public override void Update()
        {
            base.Update();
            if (Game.PCAvatar.IsAlive)
            {
                if (_entered && !_exited)
                {
                    _damageTick.ProcessAction(Time.deltaTime);
                }
            }
        }

        private void DamageTick()
        {
            Debug.Log("Damage Tick.");
            Game.SendInGameBytes(InGame_Packets.ReportHitByWallPacket(_castID));
        }

    }

}