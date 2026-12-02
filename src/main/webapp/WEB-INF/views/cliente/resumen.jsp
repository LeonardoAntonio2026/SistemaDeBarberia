<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:set var="repro" value="${not empty cita}"/>
<c:set var="p" value="${propuesta}"/>
<div class="page-head"><h1>${repro ? 'Confirmar cambio' : 'Confirmar cita'}</h1></div>
<div class="card narrow">
  <p class="eyebrow">${repro ? 'Resumen del cambio' : 'Resumen de tu cita'}</p>
  <div class="sum-row"><span>Servicio</span><b><c:out value="${p.servicio.nombre}"/></b></div>
  <c:choose>
    <c:when test="${repro}">
      <div class="sum-row"><span>Antes</span><b class="strike">${cita.fechaCorta} · ${cita.horaTexto}</b></div>
      <div class="sum-row"><span>Nuevo horario</span><b>${p.fechaCorta} · ${p.horaTexto} – ${p.horaFinTexto}</b></div>
      <div class="sum-row"><span>Duración</span><b>${p.servicio.duracionMin} min</b></div>
    </c:when>
    <c:otherwise>
      <div class="sum-row"><span>Fecha</span><b>${p.fechaCorta}</b></div>
      <div class="sum-row"><span>Hora</span><b>${p.horaTexto} – ${p.horaFinTexto}</b></div>
      <div class="sum-row"><span>Duración</span><b>${p.servicio.duracionMin} min</b></div>
      <div class="sum-row"><span>Precio</span><b>${p.servicio.precioTexto}</b></div>
    </c:otherwise>
  </c:choose>
  <p class="sm muted">El barbero se asigna automáticamente al confirmar.</p>
  <div class="btn-row">
    <a class="btn btn-ghost" href="${ctx}/cliente/agendar?fecha=${p.fechaIso}&${repro ? 'reprogramar='.concat(cita.id) : 'servicio='.concat(p.servicio.id)}">Cambiar</a>
    <form method="post" action="${ctx}/cliente/agendar">
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
      <input type="hidden" name="accion" value="confirmar">
      <input type="hidden" name="fecha" value="${p.fechaIso}">
      <input type="hidden" name="hora" value="${hora}">
      <c:choose>
        <c:when test="${repro}"><input type="hidden" name="reprogramar" value="${cita.id}"></c:when>
        <c:otherwise><input type="hidden" name="servicio" value="${p.servicio.id}"></c:otherwise>
      </c:choose>
      <button class="btn btn-primary" type="submit">Confirmar</button>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
