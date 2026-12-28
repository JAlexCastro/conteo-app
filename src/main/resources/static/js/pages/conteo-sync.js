(() => {
  const status = document.getElementById('conteoSyncStatus');
  if (!status) return;

  const inventoryId = status.dataset.inventarioId;
  let retryDelay = 1000;
  let socket;
  let retryHandle;
  let sessionEnded = false;
  // El servidor solo acepta conexiones que incluyan el token de esta página.
  const csrfToken = document.querySelector('meta[name="csrf-token"]').content;
  const csrfHeader = document.querySelector('meta[name="csrf-header"]').content;

  async function synchronize(message) {
    try {
      const response = await fetch(`/inventarios/${inventoryId}/conteos/sync`, {
        credentials: 'same-origin',
        headers: { Accept: 'application/json' }
      });
      if (response.redirected && new URL(response.url).pathname === '/login') {
        sessionEnded = true;
        window.clearTimeout(retryHandle);
        socket.close();
        throw new Error('Tu sesión se cerró. Anota lo que falta guardar y vuelve a ingresar.');
      }
      if (!response.ok) throw new Error('No se pudo sincronizar desde PostgreSQL.');
      const records = await response.json();
      status.textContent = `${message} ${records.length} ubicaciones contabilizadas en este inventario.`;
      status.hidden = false;
    } catch (error) {
      status.textContent = error.message;
      status.hidden = false;
    }
  }

  function connect() {
    const scheme = location.protocol === 'https:' ? 'wss:' : 'ws:';
    socket = new WebSocket(`${scheme}//${location.host}/ws`);
    socket.onopen = () => {
      socket.send(`CONNECT\naccept-version:1.2\nheart-beat:0,0\n${csrfHeader}:${csrfToken}\n\n\0`);
    };
    socket.onmessage = event => {
      const frame = String(event.data);
      if (frame.startsWith('CONNECTED')) {
        retryDelay = 1000;
        socket.send(`SUBSCRIBE\nid:inventory-${inventoryId}\ndestination:/topic/inventarios/${inventoryId}/conteos\nack:auto\n\n\0`);
        synchronize('Conexión restablecida. Estado actualizado desde la base de datos:');
      } else if (frame.startsWith('MESSAGE')) {
        synchronize('Otro usuario registró un cambio. Estado actualizado desde la base de datos:');
      }
    };
    socket.onclose = () => {
      if (sessionEnded) return;
      // Si no logra conectar, muestra igualmente el estado guardado o avisa que la sesión terminó.
      if (retryDelay > 1000) synchronize('Sin conexión en tiempo real. Último estado guardado:');
      retryHandle = window.setTimeout(connect, retryDelay);
      retryDelay = Math.min(retryDelay * 2, 30000);
    };
    socket.onerror = () => socket.close();
  }

  window.addEventListener('beforeunload', () => {
    window.clearTimeout(retryHandle);
    if (socket && socket.readyState < WebSocket.CLOSING) socket.close();
  });
  connect();
})();
