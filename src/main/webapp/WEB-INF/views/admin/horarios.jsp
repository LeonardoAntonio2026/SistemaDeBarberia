<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head"><h1>Horarios</h1><p class="muted">Días, horas de trabajo y servicios de cada barbero. Alimentan el calendario del cliente.</p></div>
<div class="sched">
  <div class="card barber-list">
    <c:forEach items="${barberos}" var="x">
      <a class="bl-item ${x.id == sel.id ? 'on' : ''}" href="?b=${x.id}"><span class="avatar sm"><c:out value="${x.iniciales}"/></span><span><b><c:out value="${x.nombre}"/></b><small>${resumen[x.id]}</small></span></a>
    </c:forEach>
  </div>
  <c:choose>
    <c:when test="${empty sel}">
      <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>No hay barberos registrados</b></p><p class="muted sm"><a class="link" href="${ctx}/admin/usuarios">Registra uno en Usuarios</a></p></div>
    </c:when>
    <c:otherwise>
      <div class="card">
        <h3><c:out value="${sel.nombre}"/></h3>
        <c:if test="${sinConfigurar}"><div class="note warn"><ui:icon n="alert"/><span>Este barbero no aparece en la disponibilidad hasta tener horario y al menos un servicio.</span></div></c:if>
        <form method="post" action="${ctx}/admin/horarios" novalidate>
          <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="b" value="${sel.id}">
          <p class="eyebrow">Días laborales *</p>
          <div class="day-checks">
            <c:forEach items="${semana}" var="d">
              <label class="chk"><input type="checkbox" name="dia" value="${d.numero}" ${form.dias.contains(d.numero) ? 'checked' : ''}><span>${d.corto}</span></label>
            </c:forEach>
          </div>
          <div class="form-grid four">
            <div class="field"><label for="he">Hora de entrada *</label><input type="time" id="he" name="entrada" step="1800" value="${fn:escapeXml(form.entrada)}" required></div>
            <div class="field"><label for="hs">Hora de salida *</label><input type="time" id="hs" name="salida" step="1800" value="${fn:escapeXml(form.salida)}" required></div>
            <div class="field"><label for="di">Inicio de descanso</label><input type="time" id="di" name="descansoIni" step="1800" value="${fn:escapeXml(form.descansoIni)}"></div>
            <div class="field"><label for="df">Fin de descanso</label><input type="time" id="df" name="descansoFin" step="1800" value="${fn:escapeXml(form.descansoFin)}"></div>
          </div>
          <p class="eyebrow">Servicios que realiza</p>
          <div class="day-checks">
            <c:forEach items="${servicios}" var="s">
              <label class="chk wide"><input type="checkbox" name="svc" value="${s.id}" ${form.servicios.contains(s.id) ? 'checked' : ''}><span><c:out value="${s.nombre}"/>${s.activo ? '' : ' (inactivo)'}</span></label>
            </c:forEach>
          </div>
          <div class="btn-row end"><button class="btn btn-primary" type="submit">Guardar horario</button></div>
        </form>
        <p class="eyebrow mt">Horario semanal actual</p>
        <c:choose>
          <c:when test="${tieneHorario}">
            <div class="week-mini">
              <c:forEach items="${semana}" var="d">
                <div class="${not empty d.h ? 'on' : ''}"><small>${d.corto}</small><b><c:choose><c:when test="${not empty d.h}">${d.h.entradaTexto}<br>${d.h.salidaTexto}</c:when><c:otherwise>—</c:otherwise></c:choose></b></div>
              </c:forEach>
            </div>
            <c:if test="${not empty descansoTexto}"><p class="sm muted">Descanso diario: ${descansoTexto}</p></c:if>
          </c:when>
          <c:otherwise><p class="muted sm">Sin horario configurado.</p></c:otherwise>
        </c:choose>
      </div>
    </c:otherwise>
  </c:choose>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
