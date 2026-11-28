using UnityEditor.Rendering.PostProcessing;
using UnityEngine;
namespace Magus
{

    public class GO_Randomizer : MonoBehaviour
    {
        public GameObject[] CandidatePrefabs;
        public float DefaultScaling = 1.0f;
        public float[] Scaling;

        private void Awake()
        {
            int index = SharedFunctions.RandomInt(0, CandidatePrefabs.Length - 1);
            GameObject instantiated = Instantiate(CandidatePrefabs[index]);
            if(DefaultScaling != 1.0f)
            {
                instantiated.transform.localScale = new Vector3(DefaultScaling, DefaultScaling, DefaultScaling);
            }
            else if (index < Scaling.Length)
            {
                float scaling = Scaling[index];
                instantiated.transform.localScale = new Vector3(scaling, scaling, scaling);
            }
            instantiated.transform.parent = transform;
        }
    }

}