<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<a href="${ctx}/admin/usuarios" class="back-link"><ui:icon n="left"/> Volver a usuarios</a>
<c:choose>
<c:when test="${empty u}">
  <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>Usuario no encontrado</b></p></div>
</c:when>
<c:otherwise>
  <c:set var="esYo" value="${u.id == yo.id}"/>
  <div class="row-between wrap gap">
    <div class="user-head"><span class="avatar avatar-lg"><c:out value="${u.iniciales}"/></span><div><h1><c:out value="${u.nombre}"/></h1>
      <p class="muted">${u.rol.etiqueta} · <span class="badge ${u.activo ? 'badge-atendida' : 'badge-cancelada'}">${u.activo ? 'Activo' : 'Inactivo'}</span></p></div></div>
    <c:choose>
      <c:when test="${esYo}"><span class="muted sm">No puedes deshabilitar tu propia cuenta</span></c:when>
      <c:otherwise>
        <form method="post" action="${ctx}/admin/usuarios" class="inline-form" ${u.activo ? 'data-peligro' : ''}
              data-titulo="${u.activo ? 'Deshabilitar usuario' : 'Habilitar usuario'}" data-ok="${u.activo ? 'Deshabilitar' : 'Habilitar'}"
              data-confirmar="${fn:escapeXml(u.nombre)}${u.activo ? (u.rol eq 'BARBERO' ? ' ya no podrá iniciar sesión ni aparecerá en la disponibilidad.' : ' ya no podrá iniciar sesión.') : ' podrá volver a iniciar sesión.'}">
          <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="estado"><input type="hidden" name="id" value="${u.id}">
          <button class="btn ${u.activo ? 'btn-danger' : 'btn-primary'}" type="submit">${u.activo ? 'Deshabilitar' : 'Habilitar'}</button>
        </form>
      </c:otherwise>
    </c:choose>
  </div>
  <div class="detail mt">
    <div class="card">
      <h3>Datos del usuario</h3>
      <form method="post" action="${ctx}/admin/usuarios" novalidate class="form-grid">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="actualizar"><input type="hidden" name="id" value="${u.id}">
        <div class="field span2 ${not empty errores.nombre ? 'has-error' : ''}"><label for="en">Nombre *</label><input id="en" name="nombre" required value="${fn:escapeXml(u.nombre)}" maxlength="80">
          <c:if test="${not empty errores.nombre}"><small class="field-err">${errores.nombre}</small></c:if></div>
        <div class="field span2"><label>Correo electrónico</label><input value="${fn:escapeXml(u.correo)}" disabled><small class="hint">El correo no se puede modificar.</small></div>
        <div class="field ${not empty errores.telefono ? 'has-error' : ''}"><label for="et">Teléfono</label><input id="et" name="telefono" inputmode="numeric" data-digits="10" value="${fn:escapeXml(u.telefono)}">
          <c:if test="${not empty errores.telefono}"><small class="field-err">${errores.telefono}</small></c:if></div>
        <div class="field"><label for="er">Rol *</label><select id="er" name="rol" ${esYo ? 'disabled' : ''}>
          <option value="CLIENTE" ${u.rol eq 'CLIENTE' ? 'selected' : ''}>Cliente</option>
          <option value="BARBERO" ${u.rol eq 'BARBERO' ? 'selected' : ''}>Barbero</option>
          <option value="ADMIN" ${u.rol eq 'ADMIN' ? 'selected' : ''}>Administrador</option></select></div>
        <div class="span2 btn-row end"><button class="btn btn-primary" type="submit">Guardar cambios</button></div>
      </form>
    </div>
    <div class="card side">
      <h3>Resumen</h3>
      <div class="sum-row"><span>Citas totales</span><b>${citasTotales}</b></div>
      <c:if test="${u.rol eq 'BARBERO'}">
        <div class="sum-row"><span>Citas futuras</span><b>${citasFuturas}</b></div>
        <div class="sum-row"><span>Horario</span><b>${horarioTexto}</b></div>
        <div class="sum-row"><span>Servicios</span><b>${serviciosTexto}</b></div>
        <a class="btn btn-outline btn-block" href="${ctx}/admin/horarios?b=${u.id}">Configurar horario y servicios</a>
        <c:if test="${citasFuturas > 0}"><a class="btn btn-ghost btn-block" href="${ctx}/admin/citas?barbero=${u.id}&estado=CONFIRMADA">Ver sus citas</a></c:if>
      </c:if>
      <c:if test="${u.rol eq 'CLIENTE'}"><div class="sum-row"><span>Correo verificado</span><b>${u.correoVerificado ? 'Sí' : 'No'}</b></div></c:if>
    </div>
  </div>
</c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
