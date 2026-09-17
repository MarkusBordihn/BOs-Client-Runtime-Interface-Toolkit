# Browser demo page

A small read-only page that shows what a running client reports: toolkit and Minecraft version,
runtime profile, connection mode, open screen, dimension, position and health. It is a starting
point for your own page, not part of the mod.

## Serving it

The page is plain HTML, CSS and JavaScript with no build step. Any static server works:

```shell
npx serve demo/browser
python -m http.server 8080 --directory demo/browser
```

Open the address the server prints. The page connects to `ws://127.0.0.1:25599/api/v1/ws` by
default. A client on another port or host takes query parameters:

```text
http://localhost:8080/?port=25700
http://localhost:8080/?host=192.168.0.10&port=25599
```

## Being allowed to connect

The client refuses every origin it does not know. Two ways to become known:

- **Pairing.** The page asks for a code, Minecraft shows six digits on its own screen, you type them
  into the page. The grant lasts two hours and can be revoked from the game at any time. Nothing has
  to be configured for this, and a paired page may only read the client, never drive it.
- **`allowed_origins`.** Put the origin into
  `config/client_runtime_interface_toolkit/client_runtime_interface_toolkit.properties`:

  ```properties
  allowed_origins=http://localhost:8080
  ```

  A listed origin needs no code, so list only servers you control.

An origin has to be a real one. A page opened straight from the file system sends `Origin: null`
and is always refused; serve the files over HTTP instead.

## Writing your own page

Everything the demo does goes over one WebSocket. The command `contract.get` answers with every
command, field and error code the client knows, so a page can be written against that answer alone.
`assets/toolkit.js` shows the whole flow: connect, pair, then request `status.get` and `state.get`
once per second.
