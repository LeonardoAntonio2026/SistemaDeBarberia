<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head row-between"><h1>Mis citas</h1><a class="btn btn-primary" href="${ctx}/cliente/agendar"><ui:icon n="plus"/> Agendar cita</a></div>
<div class="tabs">
  <a class="tab ${tab eq 'proximas' ? 'on' : ''}" href="?tab=proximas">Próximas <span class="count">${totalProximas}</span></a>
  <a class="tab ${tab eq 'pasadas' ? 'on' : ''}" href="?tab=pasadas">Pasadas <span class="count">${totalPasadas}</span></a>
</div>
<div class="stack">
  <c:choose>
    <c:when test="${totalProximas + totalPasadas == 0}">
      <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>${sinCitas}</b></p><p class="muted sm"><a class="link" href="${ctx}/cliente/agendar">Agenda tu primera cita</a></p></div>
    </c:when>
    <c:when test="${pagina.vacia}">
      <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>${tab eq 'proximas' ? 'No tienes citas próximas' : 'No tienes citas pasadas'}</b></p></div>
    </c:when>
    <c:otherwise>
      <c:forEach items="${pagina.elementos}" var="c">
        <div class="card appt">
          <div class="appt-date"><b>${c.dia}</b><small>${c.mesCorto}</small><small class="yr">${c.anio}</small></div>
          <div class="appt-info">
            <div class="appt-title"><b><c:out value="${c.servicioNombre}"/></b><span class="badge badge-${c.estado.css}">${c.estado.etiqueta}</span></div>
            <div class="appt-meta"><span><ui:icon n="clock"/> ${c.horaTexto} – ${c.horaFinTexto} · ${c.duracionMin} min</span><span><ui:icon n="user"/> Barbero: <c:out value="${c.barberoNombre}"/></span></div>
            <c:if test="${c.estado eq 'CANCELADA' and not empty c.motivoCancelacion}"><div class="sm muted">Motivo: <c:out value="${c.motivoCancelacion}"/></div></c:if>
            <c:if test="${c.proxima and not c.modificablePorCliente}"><div class="sm muted">Faltan menos de 2 horas: ya no se puede cancelar ni reprogramar.</div></c:if>
          </div>
          <c:if test="${c.proxima}">
            <div class="appt-actions">
              <c:choose>
                <c:when test="${c.modificablePorCliente}">
                  <a class="btn btn-ghost btn-sm" href="${ctx}/cliente/agendar?reprogramar=${c.id}">Reprogramar</a>
                  <form method="post" action="${ctx}/cliente/citas" data-titulo="Cancelar cita" data-ok="Sí, cancelar" data-peligro
                        data-confirmar="¿Seguro que quieres cancelar tu cita de ${fn:escapeXml(c.servicioNombre)} del ${c.fechaCorta} a las ${c.horaTexto}?">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="accion" value="cancelar">
                    <input type="hidden" name="id" value="${c.id}">
                    <button class="btn btn-danger btn-sm" type="submit">Cancelar</button>
                  </form>
                </c:when>
                <c:otherwise>
                  <button class="btn btn-ghost btn-sm" type="button" aria-disabled="true" data-toast="Ya no es posible reprogramar esta cita: faltan menos de 2 horas" data-toast-tipo="error">Reprogramar</button>
                  <button class="btn btn-danger btn-sm" type="button" aria-disabled="true" data-toast="Ya no es posible cancelar esta cita: faltan menos de 2 horas" data-toast-tipo="error">Cancelar</button>
                </c:otherwise>
              </c:choose>
            </div>
          </c:if>
        </div>
      </c:forEach>
    </c:otherwise>
  </c:choose>
</div>
<%@ include file="/WEB-INF/views/layout/paginacion.jspf" %>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
