<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head"><h1>Mi cuenta</h1><p class="muted">Tus datos y tu contraseña.</p></div>
<div class="two-col">
  <div class="card">
    <div class="user-head"><span class="avatar avatar-lg"><c:out value="${yo.iniciales}"/></span><div><h3 style="margin:0"><c:out value="${yo.nombre}"/></h3><p class="muted sm">${yo.rol.etiqueta}</p></div></div>
    <div class="mt">
      <div class="sum-row"><span>Correo electrónico</span><b><c:out value="${yo.correo}"/></b></div>
      <div class="sum-row"><span>Teléfono</span><b><c:out value="${empty yo.telefono ? 'No registrado' : yo.telefono}"/></b></div>
    </div>
    <p class="sm muted">Para cambiar tus datos, comunícate con el administrador.</p>
  </div>
  <div class="card">
    <h3>Cambiar contraseña</h3>
    <form method="post" action="${ctx}/perfil" novalidate>
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
      <div class="field"><label for="actual">Contraseña actual *</label>
        <div class="input-ic"><input id="actual" name="actual" type="password" required placeholder="••••••••" autocomplete="current-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div></div>
      <div class="field"><label for="nueva">Nueva contraseña *</label>
        <div class="input-ic"><input id="nueva" name="nueva" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div>
        <small class="hint">Mínimo 8 caracteres, con letras y números.</small></div>
      <div class="field"><label for="confirmar">Confirmar nueva contraseña *</label>
        <div class="input-ic"><input id="confirmar" name="confirmar" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div></div>
      <div class="btn-row end"><button class="btn btn-primary" type="submit">Guardar contraseña</button></div>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
