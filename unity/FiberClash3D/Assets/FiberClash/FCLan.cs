using System;
using System.Collections.Generic;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Threading.Tasks;

namespace FiberClash.Native
{
    // One peer, line-framed ASCII protocol. All game state is applied on the Unity main thread.
    public sealed class FCLan : IDisposable
    {
        public const int Port=27771;
        TcpListener listener; TcpClient peer; Task connecting; NetworkStream stream;
        readonly StringBuilder pending=new StringBuilder(); readonly Queue<string> messages=new Queue<string>();
        readonly byte[] buffer=new byte[8192];
        public bool Host {get;private set;}
        public bool Connected=>stream!=null;
        public string Error {get;private set;}
        public void Listen()
        {
            Host=true;listener=new TcpListener(IPAddress.Any,Port);listener.Start(1);
        }
        public void Connect(string ip)
        {
            Host=false;if(!IPAddress.TryParse(ip,out var address)||address.AddressFamily!=AddressFamily.InterNetwork)throw new ArgumentException("Enter a valid IPv4 address");
            peer=new TcpClient(AddressFamily.InterNetwork);connecting=peer.ConnectAsync(address,Port);
        }
        void Ready()
        {
            peer.NoDelay=true;peer.SendTimeout=1000;stream=peer.GetStream();
        }
        public void Poll()
        {
            if(Error!=null)return;
            try{
                if(listener!=null&&stream==null&&listener.Pending()){peer=listener.AcceptTcpClient();listener.Stop();listener=null;Ready();}
                if(connecting!=null&&connecting.IsCompleted){connecting.GetAwaiter().GetResult();connecting=null;Ready();}
                if(stream==null)return;
                if(peer.Client.Poll(0,SelectMode.SelectRead)&&peer.Available==0){Error="Disconnected";return;}
                int loops=0;while(stream.DataAvailable&&loops++<32){
                    int n=stream.Read(buffer,0,buffer.Length);if(n<=0){Error="Disconnected";return;}
                    for(int i=0;i<n;i++){char c=(char)buffer[i];if(c=='\n'){if(pending.Length>0)messages.Enqueue(pending.ToString());pending.Clear();if(messages.Count>1024)throw new InvalidOperationException("Network queue overflow");}else if(c!='\r'){pending.Append(c);if(pending.Length>4096)throw new InvalidOperationException("Invalid network message");}}
                }
            }catch(Exception e){Error=e.Message;}
        }
        public bool Take(out string message){if(messages.Count==0){message=null;return false;}message=messages.Dequeue();return true;}
        public void Send(string message)
        {
            if(stream==null||Error!=null)return;
            try{var bytes=Encoding.ASCII.GetBytes(message+"\n");stream.Write(bytes,0,bytes.Length);}catch(Exception e){Error=e.Message;}
        }
        public static string Address()
        {
            try{foreach(var ip in Dns.GetHostAddresses(Dns.GetHostName()))if(ip.AddressFamily==AddressFamily.InterNetwork&&!IPAddress.IsLoopback(ip))return ip.ToString();}catch{}
            return "—";
        }
        public void Dispose()
        {
            try{stream?.Dispose();peer?.Close();listener?.Stop();}catch{}stream=null;peer=null;listener=null;connecting=null;messages.Clear();pending.Clear();
        }
    }
}
