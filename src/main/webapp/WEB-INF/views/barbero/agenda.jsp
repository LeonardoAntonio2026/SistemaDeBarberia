<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:set var="vistaQs" value="${semanal ? 'semana' : 'dia'}"/>
<c:set var="cancQs" value="${canceladas ? '&canc=1' : ''}"/>
<div class="page-head row-between wrap">
  <div><h1>Mi agenda</h1><p class="muted">${subtitulo}</p></div>
  <div class="toolbar">
    <form method="get" action="${ctx}/barbero/agenda" data-sin-carga class="inline-form">
      <input type="hidden" name="vista" value="${vistaQs}"><input type="hidden" name="fecha" value="${fecha}">
      <label class="switch"><input type="checkbox" name="canc" value="1" data-auto ${canceladas ? 'checked' : ''}><span></span>Mostrar canceladas</label>
    </form>
    <div class="nav-btns">
      <a class="icon-btn bordered" href="?vista=${vistaQs}&fecha=${anterior}${cancQs}" aria-label="Anterior"><ui:icon n="left"/></a>
      <a class="btn btn-outline btn-sm" href="?vista=${vistaQs}&fecha=${hoy}${cancQs}">Hoy</a>
      <a class="icon-btn bordered" href="?vista=${vistaQs}&fecha=${siguiente}${cancQs}" aria-label="Siguiente"><ui:icon n="right"/></a>
    </div>
    <div class="seg"><a class="${semanal ? '' : 'on'}" href="?vista=dia&fecha=${fecha}${cancQs}">Día</a><a class="${semanal ? 'on' : ''}" href="?vista=semana&fecha=${fecha}${cancQs}">Semana</a></div>
  </div>
</div>

<c:choose>
  <c:when test="${not semanal}">
    <c:set var="col" value="${columnas[0]}"/>
    <div class="agenda-day">
      <aside class="stack">
        <div class="card">
          <p class="eyebrow">Resumen del día</p>
          <div class="kpis">
            <div class="kpi"><b>${kTotal}</b><small>Citas</small></div>
            <div class="kpi"><b>${kAtendidas}</b><small>Atendidas</small></div>
            <div class="kpi"><b>${kPendientes}</b><small>Pendientes</small></div>
            <div class="kpi"><b>${kNoAsistio}</b><small>No asistió</small></div>
          </div>
          <c:if test="${not empty siguienteCita}">
            <a class="next" href="${ctx}/barbero/cita?id=${siguienteCita.id}"><p class="eyebrow blue">Siguiente cita</p><b>${siguienteCita.horaTexto} · <c:out value="${siguienteCita.servicioNombre}"/></b><small><c:out value="${siguienteCita.clienteNombre}"/> · ${siguienteCita.duracionMin} min</small></a>
          </c:if>
        </div>
        <div class="card legend">
          <p class="eyebrow">Leyenda</p>
          <span><i class="sq confirmada"></i>Confirmada</span><span><i class="sq atendida"></i>Atendida</span>
          <span><i class="sq noasistio"></i>No asistió</span><span><i class="sq block"></i>Bloqueado (descanso, día libre)</span>
          <c:if test="${canceladas}"><span><i class="sq cancelada"></i>Cancelada</span></c:if>
        </div>
      </aside>
      <div class="card tl-card">
        <div class="tl-top"><h3>${tituloDia}</h3><small class="muted">${horarioTexto}</small></div>
        <c:if test="${not hayCitas}"><div class="empty-inline"><ui:icon n="cal"/><span>${sinCitas}</span></div></c:if>
        <div class="tl" style="height:${alto}">
          <div class="tl-axis"><c:forEach items="${eje}" var="m"><span style="top:${m[1]}">${m[0]}</span></c:forEach></div>
          <div class="tl-col"><c:forEach items="${eje}" var="m"><i style="top:${m[1]}"></i></c:forEach><%@ include file="/WEB-INF/views/barbero/columna.jspf" %></div>
        </div>
      </div>
    </div>
  </c:when>
  <c:otherwise>
    <div class="card week-card"><div class="week-scroll">
      <div class="week">
        <div class="wk-head"><span></span><c:forEach items="${columnas}" var="col"><a class="wk-day ${col.hoy ? 'today' : ''}" href="?vista=dia&fecha=${col.iso}${cancQs}"><small>${col.diaCorto}</small><b>${col.numero}</b></a></c:forEach></div>
        <div class="wk-body" style="height:${alto}">
          <div class="tl-axis"><c:forEach items="${eje}" var="m"><span style="top:${m[1]}">${m[0]}</span></c:forEach></div>
          <c:forEach items="${columnas}" var="col">
            <div class="tl-col"><c:forEach items="${eje}" var="m"><i style="top:${m[1]}"></i></c:forEach><%@ include file="/WEB-INF/views/barbero/columna.jspf" %></div>
          </c:forEach>
        </div>
      </div>
    </div>
    <c:if test="${not hayCitas}"><div class="empty-inline"><ui:icon n="cal"/><span>No tienes citas para esta semana</span></div></c:if>
    </div>
  </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
