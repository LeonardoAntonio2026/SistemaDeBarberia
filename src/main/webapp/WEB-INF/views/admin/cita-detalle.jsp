<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<a href="${ctx}/admin/citas" class="back-link"><ui:icon n="left"/> Volver a citas</a>
<c:choose>
<c:when test="${empty cita}">
  <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>Cita no encontrada</b></p></div>
</c:when>
<c:otherwise>
  <div class="row-between wrap gap head-actions"><h1>Detalle de cita</h1>
    <div class="btn-row">
      <c:if test="${puedeResultado}"><button class="btn btn-ghost" data-open="m-res">${cita.confirmada ? 'Registrar resultado' : 'Corregir resultado'}</button></c:if>
      <c:if test="${cita.confirmada}">
        <c:choose>
          <c:when test="${empty disponibles}"><button class="btn btn-outline" type="button" aria-disabled="true" data-toast="No hay barberos disponibles en este horario">Reasignar barbero</button></c:when>
          <c:otherwise><button class="btn btn-outline" data-open="m-reas">Reasignar barbero</button></c:otherwise>
        </c:choose>
        <button class="btn btn-danger" data-open="m-canc">Cancelar cita</button>
      </c:if>
    </div>
  </div>
  <div class="detail">
    <div class="card">
      <div class="card-title row-between"><h2><c:out value="${cita.servicioNombre}"/></h2><span class="badge badge-${cita.estado.css}">${cita.estado.etiqueta}</span></div>
      <div class="info-grid">
        <div class="info-item"><span class="info-ic"><ui:icon n="userL"/></span><div><small>Cliente</small><b><c:out value="${cita.clienteNombre}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="phone"/></span><div><small>Teléfono</small><b><c:out value="${empty cita.clienteTelefono ? 'No registrado' : cita.clienteTelefono}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="mail"/></span><div><small>Correo electrónico</small><b><c:out value="${cita.clienteCorreo}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="scissors"/></span><div><small>Servicio</small><b><c:out value="${cita.servicioNombre}"/> · ${cita.duracionMin} min</b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="userL"/></span><div><small>Barbero asignado</small><b><c:out value="${cita.barberoNombre}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="cal"/></span><div><small>Fecha y hora</small><b>${cita.fechaCorta} · ${cita.horaTexto} – ${cita.horaFinTexto}</b></div></div>
      </div>
      <c:if test="${cita.estado eq 'CANCELADA'}"><div class="banner red"><b>Cita cancelada</b><span>Motivo: <c:out value="${empty cita.motivoCancelacion ? 'Sin motivo' : cita.motivoCancelacion}"/></span></div></c:if>
    </div>
    <div class="card side"><h3>Historial</h3>
      <ol class="timeline">
        <c:forEach items="${historial}" var="h" varStatus="st">
          <li class="${st.last ? 'last' : ''}"><b><c:out value="${h.detalle}"/></b><small>${h.fechaTexto}</small></li>
        </c:forEach>
      </ol>
    </div>
  </div>

  <%-- Modal: cancelar (RF-19) --%>
  <div class="modal-wrap" id="m-canc" hidden>
    <form class="modal" method="post" action="${ctx}/admin/citas" role="dialog" aria-modal="true" aria-label="Cancelar cita" novalidate>
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="cancelar"><input type="hidden" name="id" value="${cita.id}">
      <div class="modal-head"><h3>Cancelar cita</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
      <div class="modal-body">
        <p class="muted">Se cancelará la cita de <b><c:out value="${cita.clienteNombre}"/></b> del ${cita.fechaCorta} a las ${cita.horaTexto}. El horario quedará libre.</p>
        <div class="field"><label for="mot">Motivo de cancelación *</label><textarea id="mot" name="motivo" rows="3" maxlength="200" required placeholder="Ej. El barbero se reportó enfermo"></textarea></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-ghost" data-close>Volver</button><button class="btn btn-danger" type="submit">Cancelar cita</button></div>
    </form>
  </div>

  <%-- Modal: reasignar (RF-20) --%>
  <c:if test="${not empty disponibles}">
  <div class="modal-wrap" id="m-reas" hidden>
    <form class="modal" method="post" action="${ctx}/admin/citas" role="dialog" aria-modal="true" aria-label="Reasignar barbero" novalidate>
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="reasignar"><input type="hidden" name="id" value="${cita.id}">
      <div class="modal-head"><h3>Reasignar barbero</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
      <div class="modal-body">
        <p class="muted sm">Solo se muestran barberos activos, con el servicio <b><c:out value="${cita.servicioNombre}"/></b> y libres el ${cita.fechaCorta} a las ${cita.horaTexto}. La fecha y hora no cambian.</p>
        <div class="field"><label for="nb">Nuevo barbero *</label><select id="nb" name="barbero" required>
          <c:forEach items="${disponibles}" var="b"><option value="${b.id}"><c:out value="${b.nombre}"/></option></c:forEach></select></div>
        <div class="field"><label for="mr">Motivo</label><input id="mr" name="motivo" maxlength="150" placeholder="Ej. ${fn:escapeXml(cita.barberoNombre)} no estaba disponible"></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-ghost" data-close>Volver</button><button class="btn btn-primary" type="submit">Reasignar</button></div>
    </form>
  </div>
  </c:if>

  <%-- Modal: registrar / corregir resultado --%>
  <c:if test="${puedeResultado}">
  <div class="modal-wrap" id="m-res" hidden>
    <form class="modal" method="post" action="${ctx}/admin/citas" role="dialog" aria-modal="true" aria-label="Resultado" novalidate>
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="resultado"><input type="hidden" name="id" value="${cita.id}">
      <div class="modal-head"><h3>${cita.confirmada ? 'Registrar resultado' : 'Corregir resultado'}</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
      <div class="modal-body">
        <p class="muted sm">Como administrador puedes registrar o corregir el resultado aunque haya pasado el día de la cita.</p>
        <div class="field"><label for="rs">Resultado *</label><select id="rs" name="estado">
          <option value="ATENDIDA" ${cita.estado eq 'ATENDIDA' ? 'selected' : ''}>Atendida</option>
          <option value="NO_ASISTIO" ${cita.estado eq 'NO_ASISTIO' ? 'selected' : ''}>No asistió</option></select></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-ghost" data-close>Volver</button><button class="btn btn-primary" type="submit">Guardar</button></div>
    </form>
  </div>
  </c:if>
</c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
