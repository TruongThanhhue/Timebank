# Gõ phím vào cửa sổ console của tiến trình khác, như người dùng dán khóa rồi nhấn Enter.
param([int]$Id, [string]$Text)
Add-Type -TypeDefinition @'
using System; using System.Runtime.InteropServices;
public static class Keys {
  [StructLayout(LayoutKind.Explicit, CharSet = CharSet.Unicode)] public struct Rec { [FieldOffset(0)] public ushort Type; [FieldOffset(4)] public int Down; [FieldOffset(8)] public ushort Repeat; [FieldOffset(10)] public ushort Vk; [FieldOffset(12)] public ushort Scan; [FieldOffset(14)] public char Ch; [FieldOffset(16)] public uint State; }
  [DllImport("kernel32", SetLastError = true)] static extern bool FreeConsole();
  [DllImport("kernel32", SetLastError = true)] static extern bool AttachConsole(int id);
  [DllImport("kernel32", SetLastError = true, CharSet = CharSet.Unicode)] static extern IntPtr CreateFile(string n, uint a, uint s, IntPtr p, uint c, uint f, IntPtr t);
  [DllImport("kernel32", SetLastError = true, CharSet = CharSet.Unicode)] static extern bool WriteConsoleInputW(IntPtr h, Rec[] r, uint n, out uint w);
  public static string Send(int id, string text) {
    FreeConsole(); if (!AttachConsole(id)) return "attach " + Marshal.GetLastWin32Error();
    var h = CreateFile("CONIN$", 0xC0000000, 3, IntPtr.Zero, 3, 0, IntPtr.Zero); var r = new Rec[text.Length * 2];
    for (int i = 0; i < r.Length; i++) { char c = text[i / 2]; r[i].Type = 1; r[i].Down = i % 2 == 0 ? 1 : 0; r[i].Repeat = 1; r[i].Ch = c; r[i].Vk = (ushort)(c == '\r' ? 13 : 0); }
    uint n; bool ok = WriteConsoleInputW(h, r, (uint)r.Length, out n); return ok + " " + n + " " + Marshal.GetLastWin32Error(); } }
'@
[Keys]::Send($Id, $Text + "`r") | Set-Content "$PSScriptRoot\keys.log"
