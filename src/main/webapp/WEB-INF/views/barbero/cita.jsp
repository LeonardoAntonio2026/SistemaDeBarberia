<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:choose>
<c:when test="${empty cita}">
  <a href="${ctx}/barbero/agenda" class="back-link"><ui:icon n="left"/> Volver a mi agenda</a>
  <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>Esta cita no existe o no está asignada a ti</b></p></div>
</c:when>
<c:otherwise>
  <a href="${ctx}/barbero/agenda?fecha=${cita.fechaIso}" class="back-link"><ui:icon n="left"/> Volver a mi agenda</a>
  <h1>Detalle de cita</h1>
  <div class="detail">
    <div class="card">
      <div class="card-title row-between"><h2><c:out value="${cita.servicioNombre}"/></h2><span class="badge badge-${cita.estado.css}">${cita.estado.etiqueta}</span></div>
      <div class="info-grid">
        <div class="info-item"><span class="info-ic"><ui:icon n="userL"/></span><div><small>Cliente</small><b><c:out value="${cita.clienteNombre}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="phone"/></span><div><small>Teléfono</small><b><c:out value="${empty cita.clienteTelefono ? 'No registrado' : cita.clienteTelefono}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="scissors"/></span><div><small>Servicio</small><b><c:out value="${cita.servicioNombre}"/></b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="clockL"/></span><div><small>Duración</small><b>${cita.duracionMin} min</b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="cal"/></span><div><small>Fecha</small><b>${cita.fechaLarga}</b></div></div>
        <div class="info-item"><span class="info-ic"><ui:icon n="clockL"/></span><div><small>Hora</small><b>${cita.horaTexto} – ${cita.horaFinTexto}</b></div></div>
      </div>
      <c:if test="${cita.reasignada}"><div class="banner blue"><b>Cita reasignada</b><span>El administrador reasignó esta cita a tu agenda. Motivo: <c:out value="${empty cita.motivoReasignacion ? 'Sin motivo especificado' : cita.motivoReasignacion}"/></span></div></c:if>
      <c:if test="${cita.estado eq 'CANCELADA'}"><div class="banner red"><b>Cita cancelada</b><span>Motivo: <c:out value="${empty cita.motivoCancelacion ? 'Sin motivo' : cita.motivoCancelacion}"/></span></div></c:if>
    </div>
    <div class="card side"><h3>Registrar resultado</h3>
      <c:choose>
        <c:when test="${cita.confirmada}">
          <p class="muted sm">Marca cómo terminó la cita. Puedes hacerlo desde la hora de inicio y hasta el final del día.</p>
          <c:choose>
            <c:when test="${puede}">
              <form method="post" action="${ctx}/barbero/cita" data-titulo="Registrar resultado" data-ok="Marcar como Atendida"
                    data-confirmar="¿Marcar la cita de ${fn:escapeXml(cita.clienteNombre)} como &quot;Atendida&quot;? Esta acción no se puede deshacer.">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${cita.id}">
                <button class="btn btn-primary btn-block" name="resultado" value="ATENDIDA">Atendida</button>
              </form>
              <form method="post" action="${ctx}/barbero/cita" data-titulo="Registrar resultado" data-ok="Marcar como No asistió"
                    data-confirmar="¿Marcar la cita de ${fn:escapeXml(cita.clienteNombre)} como &quot;No asistió&quot;? Esta acción no se puede deshacer.">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${cita.id}">
                <button class="btn btn-outline btn-block" name="resultado" value="NO_ASISTIO">No asistió</button>
              </form>
            </c:when>
            <c:otherwise>
              <button class="btn btn-primary btn-block" type="button" aria-disabled="true" data-toast="${motivoBloqueo}">Atendida</button>
              <button class="btn btn-outline btn-block" type="button" aria-disabled="true" data-toast="${motivoBloqueo}">No asistió</button>
            </c:otherwise>
          </c:choose>
          <c:if test="${not iniciada}"><div class="note"><ui:icon n="info"/><span>Aún no llega la hora de inicio de esta cita.</span></div></c:if>
          <c:if test="${vencida}"><div class="note warn"><ui:icon n="alert"/><span>El plazo terminó. Solo el administrador puede registrar o corregir el resultado.</span></div></c:if>
          <div class="note warn"><ui:icon n="alert"/><span>Una vez registrado el resultado, la cita ya no se puede cancelar ni reprogramar.</span></div>
        </c:when>
        <c:when test="${cita.estado eq 'CANCELADA'}">
          <p><span class="badge badge-cancelada">Cancelada</span></p><p class="muted sm">Esta cita fue cancelada; no requiere resultado.</p>
        </c:when>
        <c:otherwise>
          <p>Resultado registrado: <span class="badge badge-${cita.estado.css}">${cita.estado.etiqueta}</span></p><p class="muted sm">Si hay un error, solicita la corrección al administrador.</p>
        </c:otherwise>
      </c:choose>
    </div>
  </div>
</c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
