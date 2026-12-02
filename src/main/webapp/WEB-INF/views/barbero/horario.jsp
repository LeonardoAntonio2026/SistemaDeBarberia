<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head"><h1>Mi horario</h1><p class="muted">Solo lectura. Lo configura el administrador.</p></div>
<div class="two-col">
  <div class="card">
    <p class="eyebrow">Horario semanal</p>
    <c:choose>
      <c:when test="${sinHorario}">
        <div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>Aún no tienes horario configurado</b></p><p class="muted sm">Mientras tanto no apareces en la disponibilidad para clientes.</p></div>
      </c:when>
      <c:otherwise>
        <table class="table"><tbody>
          <c:forEach items="${semana}" var="d">
            <tr><td><b>${d.nombre}</b></td><td class="r">
              <c:choose>
                <c:when test="${empty d.h}"><span class="muted">No laboral</span></c:when>
                <c:otherwise>${d.h.entradaTexto} – ${d.h.salidaTexto}<c:if test="${d.h.tieneDescanso}"><br><small class="muted">Descanso ${d.h.descansoInicioTexto} – ${d.h.descansoFinTexto}</small></c:if></c:otherwise>
              </c:choose>
            </td></tr>
          </c:forEach>
        </tbody></table>
      </c:otherwise>
    </c:choose>
    <p class="eyebrow mt">Servicios que realizas</p>
    <div class="chips">
      <c:forEach items="${servicios}" var="s"><span class="chip"><c:out value="${s.nombre}"/></span></c:forEach>
      <c:if test="${empty servicios}"><span class="muted sm">Sin servicios asignados</span></c:if>
    </div>
  </div>
  <div class="card">
    <p class="eyebrow">Próximos bloqueos</p>
    <c:choose>
      <c:when test="${empty bloqueos}"><p class="muted sm">No tienes bloqueos próximos.</p></c:when>
      <c:otherwise>
        <div class="stack-sm">
          <c:forEach items="${bloqueos}" var="b">
            <div class="block-item"><span class="ev-lock"><ui:icon n="lock"/></span><div><b><c:out value="${b.motivoTexto}"/></b><small>${b.fechasLargo} · ${b.horasTexto}</small></div></div>
          </c:forEach>
        </div>
      </c:otherwise>
    </c:choose>
  </div>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
