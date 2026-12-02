<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head row-between wrap"><div><h1>Usuarios</h1><p class="muted">Clientes, barberos y administradores.</p></div><button class="btn btn-primary" data-open="m-nuevo"><ui:icon n="plus"/> Registrar usuario</button></div>
<form method="get" action="${ctx}/admin/usuarios" class="card filters" data-sin-carga>
  <div class="field grow"><label for="q">Nombre</label><input id="q" name="q" placeholder="Buscar por nombre" value="${fn:escapeXml(q)}" data-auto-texto></div>
  <div class="field"><label for="rol">Rol</label><select id="rol" name="rol" data-auto><option value="">Todos</option>
    <option value="CLIENTE" ${rolSel eq 'CLIENTE' ? 'selected' : ''}>Cliente</option>
    <option value="BARBERO" ${rolSel eq 'BARBERO' ? 'selected' : ''}>Barbero</option>
    <option value="ADMIN" ${rolSel eq 'ADMIN' ? 'selected' : ''}>Administrador</option></select></div>
  <div class="field"><label for="estado">Estado</label><select id="estado" name="estado" data-auto><option value="">Todos</option>
    <option value="activo" ${estadoSel eq 'activo' ? 'selected' : ''}>Activo</option>
    <option value="inactivo" ${estadoSel eq 'inactivo' ? 'selected' : ''}>Inactivo</option></select></div>
</form>
<div class="card">
  <c:choose>
    <c:when test="${pagina.total == 0}"><div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>No hay usuarios con esos filtros</b></p></div></c:when>
    <c:otherwise>
      <div class="table-wrap"><table class="table hover"><thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          <c:forEach items="${pagina.elementos}" var="u">
            <tr data-href="${ctx}/admin/usuarios?id=${u.id}"><td><span class="avatar sm"><c:out value="${u.iniciales}"/></span> <c:out value="${u.nombre}"/></td><td><c:out value="${u.correo}"/></td><td>${u.rol.etiqueta}</td>
              <td><span class="badge ${u.activo ? 'badge-atendida' : 'badge-cancelada'}">${u.activo ? 'Activo' : 'Inactivo'}</span></td>
              <td class="r"><a class="link" href="${ctx}/admin/usuarios?id=${u.id}">Ver</a></td></tr>
          </c:forEach>
        </tbody></table></div>
      <%@ include file="/WEB-INF/views/layout/paginacion.jspf" %>
    </c:otherwise>
  </c:choose>
</div>

<%-- Modal: registrar usuario (RF-11) --%>
<div class="modal-wrap" id="m-nuevo" hidden ${abrirNuevo ? 'data-auto-open' : ''}>
  <form class="modal" method="post" action="${ctx}/admin/usuarios" role="dialog" aria-modal="true" aria-label="Registrar usuario" novalidate>
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="crear">
    <div class="modal-head"><h3>Registrar usuario</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
    <div class="modal-body"><div class="form-grid">
      <div class="field span2 ${not empty errores.nombre ? 'has-error' : ''}"><label for="un">Nombre *</label><input id="un" name="nombre" required maxlength="80" value="${fn:escapeXml(form.nombre)}">
        <c:if test="${not empty errores.nombre}"><small class="field-err">${errores.nombre}</small></c:if></div>
      <div class="field span2 ${not empty errores.correo ? 'has-error' : ''}"><label for="uc">Correo electrónico *</label><input id="uc" name="correo" type="email" required value="${fn:escapeXml(form.correo)}">
        <c:if test="${not empty errores.correo}"><small class="field-err">${errores.correo}</small></c:if></div>
      <div class="field ${not empty errores.telefono ? 'has-error' : ''}"><label for="ut">Teléfono *</label><input id="ut" name="telefono" required inputmode="numeric" data-digits="10" placeholder="10 dígitos" value="${fn:escapeXml(form.telefono)}">
        <c:if test="${not empty errores.telefono}"><small class="field-err">${errores.telefono}</small></c:if></div>
      <div class="field ${not empty errores.rol ? 'has-error' : ''}"><label for="ur">Rol *</label><select id="ur" name="rol" required>
        <option value="BARBERO" ${form.rol eq 'BARBERO' ? 'selected' : ''}>Barbero</option><option value="ADMIN" ${form.rol eq 'ADMIN' ? 'selected' : ''}>Administrador</option></select>
        <c:if test="${not empty errores.rol}"><small class="field-err">${errores.rol}</small></c:if></div>
      <div class="field span2 ${not empty errores.password ? 'has-error' : ''}"><label for="up">Contraseña temporal *</label><input id="up" name="password" required value="${fn:escapeXml(passTemporal)}" autocomplete="off"><small class="hint">Compártela con el usuario para su primer acceso.</small>
        <c:if test="${not empty errores.password}"><small class="field-err">${errores.password}</small></c:if></div>
      <div class="note span2"><ui:icon n="info"/><span>Un barbero nuevo no aparece en la disponibilidad hasta que le configures servicios y horario.</span></div>
    </div></div>
    <div class="modal-foot"><button type="button" class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" type="submit">Registrar</button></div>
  </form>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
