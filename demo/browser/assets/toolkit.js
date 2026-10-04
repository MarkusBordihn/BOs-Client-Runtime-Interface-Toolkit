"use strict";

(function () {
  const DEFAULT_HOST = "127.0.0.1";
  const DEFAULT_PORT = "25599";
  const TOKEN_STORAGE_KEY = "client_runtime_interface_toolkit.grant";
  const READOUT_INTERVAL_MILLIS = 1000;
  const RECONNECT_DELAY_MILLIS = 3000;

  const pending = new Map();
  const connectionStatus = document.getElementById("connection");
  const pairingSection = document.getElementById("pairing");
  const pairingForm = document.getElementById("pairing-form");
  const pairingCode = document.getElementById("pairing-code");
  const pairingStatus = document.getElementById("pairing-status");
  const readoutSection = document.getElementById("readout");

  let socket = null;
  let nextRequestId = 1;
  let pairingId = null;
  let readoutTimer = null;

  function endpoint() {
    const parameters = new URLSearchParams(window.location.search);

    return (
        "ws://" +
        (parameters.get("host") || DEFAULT_HOST) +
        ":" +
        (parameters.get("port") || DEFAULT_PORT) +
        "/api/v1/ws"
    );
  }

  function storedToken() {
    try {
      return window.sessionStorage.getItem(TOKEN_STORAGE_KEY);
    } catch (error) {
      return null;
    }
  }

  function storeToken(token) {
    try {
      window.sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
    } catch (error) {
      return;
    }
  }

  function forgetToken() {
    try {
      window.sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    } catch (error) {
      return;
    }
  }

  function write(elementId, text) {
    document.getElementById(elementId).textContent = text;
  }

  function request(command, params) {
    const id = "r" + nextRequestId++;
    return new Promise(function (resolve, reject) {
      pending.set(id, {resolve: resolve, reject: reject});
      socket.send(JSON.stringify(
          {id: id, type: "request", command: command, params: params}));
    });
  }

  function settle(message) {
    const waiting = pending.get(message.id);
    if (!waiting) {
      return;
    }

    pending.delete(message.id);
    if (message.type === "error") {
      waiting.reject(message.error);
      return;
    }

    waiting.resolve(message.result);
  }

  function rejectAllPending(reason) {
    pending.forEach(function (waiting) {
      waiting.reject(reason);
    });
    pending.clear();
  }

  function askForPairingCode() {
    pairingSection.hidden = false;
    pairingStatus.textContent = "";
    return request("browser.pair", {action: "request"})
    .then(function (result) {
      pairingId = result.pairingId;
      pairingCode.value = "";
      pairingCode.focus();
    })
    .catch(function (error) {
      pairingStatus.textContent = error.message;
    });
  }

  function confirmPairingCode(code) {
    return request("browser.pair",
        {action: "confirm", pairingId: pairingId, code: code})
    .then(function (result) {
      storeToken(result.token);
      pairingSection.hidden = true;
      startReadout();
    })
    .catch(function (error) {
      return askForPairingCode().then(function () {
        pairingStatus.textContent = error.message;
      });
    });
  }

  function authenticate(token) {
    socket.send(JSON.stringify({type: "auth", secret: token}));
  }

  function describePosition(position) {
    if (!position) {
      return "unknown";
    }

    return (
        position.x.toFixed(1) + " / " + position.y.toFixed(1) + " / "
        + position.z.toFixed(1)
    );
  }

  function describeHealth(vitals) {
    if (!vitals) {
      return "unknown";
    }

    return vitals.health.toFixed(1) + " of " + vitals.maxHealth.toFixed(1);
  }

  function describeScreen(screen) {
    if (!screen || !screen.open) {
      return "none";
    }

    return screen.title || screen.id || screen.className || "open";
  }

  function readStatus() {
    return request("status.get", {}).then(function (result) {
      write("field-toolkit", result.toolkitVersion + " on " + result.loader);
      write("field-minecraft", result.minecraftVersion);
      write("field-profile", result.runtimeProfile);
      write("field-connection", result.connectionMode);
    });
  }

  function readState() {
    return request("state.get", {include: ["player", "world", "screen"]}).then(
        function (result) {
          const state = result.state || {};
          write("field-screen", describeScreen(state.screen));
          write("field-dimension",
              state.world ? state.world.dimension : "unknown");
          write("field-position",
              describePosition(state.player && state.player.position));
          write("field-health",
              describeHealth(state.player && state.player.vitals));
        });
  }

  function refresh() {
    Promise.all([readStatus(), readState()]).catch(function (error) {
      connectionStatus.textContent = error.message;
    });
  }

  function startReadout() {
    readoutSection.hidden = false;
    connectionStatus.textContent = "Reading this client.";
    refresh();
    readoutTimer = window.setInterval(refresh, READOUT_INTERVAL_MILLIS);
  }

  function stopReadout() {
    if (readoutTimer !== null) {
      window.clearInterval(readoutTimer);
      readoutTimer = null;
    }
  }

  function connect() {
    connectionStatus.textContent = "Connecting to the client.";
    socket = new WebSocket(endpoint());

    socket.addEventListener("open", function () {
      const token = storedToken();
      if (token) {
        authenticate(token);
        return;
      }

      askForPairingCode();
    });

    socket.addEventListener("message", function (event) {
      const message = JSON.parse(event.data);
      if (message.type === "auth.ok") {
        startReadout();
        return;
      }

      if (message.type === "error" && !message.id) {
        forgetToken();
        askForPairingCode();
        return;
      }

      settle(message);
    });

    socket.addEventListener("close", function () {
      stopReadout();
      rejectAllPending({message: "The connection to the client was closed."});
      readoutSection.hidden = true;
      pairingSection.hidden = true;
      connectionStatus.textContent = "The client closed the connection, trying again.";
      window.setTimeout(connect, RECONNECT_DELAY_MILLIS);
    });
  }

  pairingForm.addEventListener("submit", function (event) {
    event.preventDefault();
    confirmPairingCode(pairingCode.value.trim());
  });

  connect();
})();
