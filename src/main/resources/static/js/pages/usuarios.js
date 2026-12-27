(() => {
  const table = document.getElementById('usuariosTabla');
  const message = document.getElementById('usuariosMensaje');
  const csrfToken = document.querySelector('meta[name="csrf-token"]').content;
  const csrfHeader = document.querySelector('meta[name="csrf-header"]').content;
  const roles = ['MASTER', 'FISCALIZADOR', 'CONTADOR'];

  async function request(url, options = {}) {
    const headers = new Headers(options.headers || {});
    headers.set(csrfHeader, csrfToken);
    if (options.body) headers.set('Content-Type', 'application/json');
    const response = await fetch(url, { ...options, headers, credentials: 'same-origin' });
    if (!response.ok) {
      const result = await response.json().catch(() => ({}));
      throw new Error(result.error || `La operación falló (${response.status}).`);
    }
    return response.status === 204 ? null : response.json();
  }

  function show(text, failed = false) {
    message.textContent = text;
    message.className = failed ? 'alert error' : 'alert success';
    message.hidden = false;
  }

  async function loadUsers() {
    table.replaceChildren();
    const users = await request('/usuarios');
    for (const user of users) {
      const row = document.createElement('tr');
      const usernameCell = document.createElement('td');
      const username = document.createElement('input');
      username.value = user.username;
      username.maxLength = 100;
      usernameCell.append(username);
      const roleCell = document.createElement('td');
      const role = document.createElement('select');
      roles.forEach(value => {
        const option = document.createElement('option'); option.value = value; option.textContent = value;
        option.selected = value === user.role; role.append(option);
      });
      roleCell.append(role);
      const stateCell = document.createElement('td');
      stateCell.textContent = user.active ? 'Activo' : 'Desactivado';
      const passwordCell = document.createElement('td');
      const password = document.createElement('input');
      password.type = 'password'; password.minLength = 12; password.maxLength = 128;
      password.placeholder = 'Nueva contraseña'; password.autocomplete = 'new-password';
      passwordCell.append(password);
      const actions = document.createElement('td');
      const save = document.createElement('button'); save.type = 'button'; save.textContent = 'Guardar datos';
      save.addEventListener('click', async () => {
        try {
          await request(`/usuarios/${user.id}`, { method: 'PUT', body: JSON.stringify({ username: username.value, role: role.value }) });
          show('Datos de usuario actualizados.'); await loadUsers();
        } catch (error) { show(error.message, true); }
      });
      const reset = document.createElement('button'); reset.type = 'button'; reset.textContent = 'Restablecer contraseña';
      reset.addEventListener('click', async () => {
        try {
          await request(`/usuarios/${user.id}/password`, { method: 'PUT', body: JSON.stringify({ password: password.value }) });
          password.value = ''; show('Contraseña restablecida.');
        } catch (error) { show(error.message, true); }
      });
      const deactivate = document.createElement('button'); deactivate.type = 'button'; deactivate.textContent = 'Desactivar';
      deactivate.disabled = !user.active;
      deactivate.addEventListener('click', async () => {
        if (!window.confirm(`¿Desactivar a ${user.username}?`)) return;
        try { await request(`/usuarios/${user.id}`, { method: 'DELETE' }); show('Cuenta desactivada.'); await loadUsers(); }
        catch (error) { show(error.message, true); }
      });
      actions.append(save, document.createTextNode(' '), reset, document.createTextNode(' '), deactivate);
      row.append(usernameCell, roleCell, stateCell, passwordCell, actions);
      table.append(row);
    }
  }

  document.getElementById('crearUsuario').addEventListener('submit', async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      await request('/usuarios', { method: 'POST', body: JSON.stringify({ username: form.get('username'), password: form.get('password'), role: form.get('role') }) });
      event.currentTarget.reset(); show('Usuario creado.'); await loadUsers();
    } catch (error) { show(error.message, true); }
  });

  loadUsers().catch(error => show(error.message, true));
})();
