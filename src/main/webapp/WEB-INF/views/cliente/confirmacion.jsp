<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="card narrow success-card">
  <div class="ok-ic"><ui:icon n="check"/></div>
  <h2>${mensaje}</h2>
  <div class="sum-row"><span>Servicio</span><b><c:out value="${cita.servicioNombre}"/></b></div>
  <div class="sum-row"><span>Barbero</span><b><c:out value="${cita.barberoNombre}"/></b></div>
  <div class="sum-row"><span>Fecha</span><b>${cita.fechaCorta}</b></div>
  <div class="sum-row"><span>Hora</span><b>${cita.horaTexto} – ${cita.horaFinTexto}</b></div>
  <div class="btn-row"><a class="btn btn-ghost" href="${ctx}/cliente/agendar">Agendar otra</a><a class="btn btn-primary" href="${ctx}/cliente/citas">Ver mis citas</a></div>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
