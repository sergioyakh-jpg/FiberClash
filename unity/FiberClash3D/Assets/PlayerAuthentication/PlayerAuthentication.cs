using System.Threading.Tasks;
using UnityEngine;

// Offline demo: no Unity Gaming Services initialization or network sign-in.
public static class PlayerAuthentication
{
    public static Task<bool> SignedIn => Task.FromResult(false);
}
