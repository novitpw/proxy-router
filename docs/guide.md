**Proxy Router** lets you choose how Minecraft connects to each multiplayer server. Use a proxy for just one server, route your entire list through a shared profile, or keep a local server on a direct connection. The same rules apply to server list pings and joining the game.

## Getting started

Install **Fabric Loader 0.20.1 or newer** or **NeoForge**. Download the JAR for your loader and Minecraft version from [GitHub Releases](https://github.com/novitpw/proxy-router/releases) and put it in `mods`.

1. Open **Multiplayer → Global proxy**. Connections are direct by default.
2. Select **SOCKS5** or **HTTP CONNECT** and enter the proxy address, for example `127.0.0.1:1080`. Add credentials if needed.
3. Click **Save**, then **Refresh** the server list. Join a server and open **F3** to see which proxy the connection is using.

## Use a different route for one server

Select the server, open **Edit → Server Proxy Settings** and choose a proxy or **Direct**. To remove the override, choose **Use global settings**. You can also set a rule from **Direct Connection**. Rules match the server address and port.

**Proxy Profiles** lets you reuse settings across multiple servers. Edit a profile once to update every rule that uses it. Changes take effect on the next connection.

## DNS and privacy

- **Via proxy** sends the server name to the proxy. This skips Minecraft's SRV lookup. If a server uses SRV, enter its final host and port or use **Local + SRV**.
- **Local + SRV** looks up server addresses on your device. The game still connects through the proxy. The proxy's own hostname is always resolved locally.
- If the selected proxy fails, the connection fails without retrying directly. Microsoft sign-in, other web traffic and LAN discovery are outside the mod's scope.
- **Test Proxy** makes an HTTPS request to [api.ipify.org](https://api.ipify.org) through the selected proxy only when you click it. It shows the public IP and response time. A successful test does not guarantee access to a particular game server.
- **Passwords are stored in plain text** in `config/proxy-router.json`. Remove credentials before sharing the file.
