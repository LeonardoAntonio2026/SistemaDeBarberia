<c:set var="codigo" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="titulo" value="Algo salió mal"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<a href="${ctx}/" class="back-link"><ui:icon n="left"/> Ir al inicio</a>
<div class="card">
  <div class="empty"><div class="empty-ic"><ui:icon n="alert"/></div>
    <c:choose>
      <c:when test="${codigo == 404}"><p><b>No encontramos esta página</b></p><p class="muted sm">Revisa la dirección o regresa al inicio.</p></c:when>
      <c:when test="${codigo == 403}"><p><b>No tienes permiso para hacer esto</b></p><p class="muted sm">Si el formulario llevaba mucho tiempo abierto, vuelve a abrir la página e inténtalo de nuevo.</p></c:when>
      <c:when test="${codigo == 429}"><p><b>Demasiadas solicitudes</b></p><p class="muted sm">Espera unos segundos antes de volver a intentarlo.</p></c:when>
      <c:when test="${codigo == 405}"><p><b>Acción no permitida</b></p><p class="muted sm">Regresa al inicio y vuelve a intentarlo.</p></c:when>
      <c:otherwise><p><b>No pudimos completar la operación</b></p><p class="muted sm">Ocurrió un problema con el servidor o con la base de datos. Inténtalo de nuevo en unos momentos.</p></c:otherwise>
    </c:choose>
  </div>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
