<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<c:set var="repro" value="${not empty cita}"/>
<c:set var="base" value="${repro ? 'reprogramar='.concat(cita.id) : 'servicio='.concat(servicio.id)}"/>
<div class="page-head">
  <c:if test="${repro}"><a href="${ctx}/cliente/citas" class="back-link"><ui:icon n="left"/> Volver a mis citas</a></c:if>
  <h1>${repro ? 'Reprogramar cita' : 'Agenda una cita'}</h1>
  <c:if test="${repro}"><p class="muted">Cita actual: <b><c:out value="${cita.servicioNombre}"/></b> · ${cita.fechaCorta} · ${cita.horaTexto}</p></c:if>
</div>
<div class="booking">
  <section class="card bk-col" id="paso-servicio" tabindex="-1" aria-labelledby="lbl-servicio"><div class="step-lbl" id="lbl-servicio"><span>1</span>Servicio</div>
    <c:choose>
      <c:when test="${empty servicios}"><div class="placeholder">Por ahora no hay servicios disponibles.</div></c:when>
      <c:otherwise>
        <c:forEach items="${servicios}" var="s">
          <c:choose>
            <c:when test="${repro}">
              <button class="svc-opt ${s.id == servicio.id ? 'on' : ''}" disabled><span><b><c:out value="${s.nombre}"/></b><small>${s.duracionMin} min</small></span><span class="price">${s.precioTexto}</span></button>
            </c:when>
            <c:otherwise>
              <a class="svc-opt ${s.id == servicio.id ? 'on' : ''}" href="?servicio=${s.id}&mes=${mes}" ${s.id == servicio.id ? 'aria-current="true"' : ''}><span><b><c:out value="${s.nombre}"/></b><small>${s.duracionMin} min</small></span><span class="price">${s.precioTexto}</span></a>
            </c:otherwise>
          </c:choose>
        </c:forEach>
        <c:if test="${repro}"><p class="sm muted">Al reprogramar se conserva el mismo servicio.</p></c:if>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="card bk-col" id="paso-dia" tabindex="-1" aria-labelledby="lbl-dia"><div class="step-lbl" id="lbl-dia"><span>2</span>Día</div>
    <c:choose>
      <c:when test="${empty servicio}"><div class="placeholder">Primero elige un servicio.</div></c:when>
      <c:otherwise>
        <div class="cal-head">
          <c:choose>
            <c:when test="${not empty mesAnterior}"><a class="icon-btn bordered" href="?${base}&mes=${mesAnterior}" aria-label="Mes anterior"><ui:icon n="left"/></a></c:when>
            <c:otherwise><button class="icon-btn bordered" disabled aria-label="Mes anterior"><ui:icon n="left"/></button></c:otherwise>
          </c:choose>
          <b>${mesTexto}</b>
          <c:choose>
            <c:when test="${not empty mesSiguiente}"><a class="icon-btn bordered" href="?${base}&mes=${mesSiguiente}" aria-label="Mes siguiente"><ui:icon n="right"/></a></c:when>
            <c:otherwise><button class="icon-btn bordered" disabled aria-label="Mes siguiente"><ui:icon n="right"/></button></c:otherwise>
          </c:choose>
        </div>
        <div class="cal-grid cal-dow"><span>Lun</span><span>Mar</span><span>Mié</span><span>Jue</span><span>Vie</span><span>Sáb</span><span>Dom</span></div>
        <div class="cal-grid">
          <c:forEach items="${celdas}" var="d">
            <c:choose>
              <c:when test="${empty d}"><span></span></c:when>
              <c:when test="${d.disponible}"><a class="day av ${d.seleccionado ? 'on' : ''} ${d.hoy ? 'today' : ''}" href="?${base}&mes=${mes}&fecha=${d.iso}" aria-label="${d.etiqueta}" ${d.seleccionado ? 'aria-current="date"' : ''}>${d.numero}<i></i></a></c:when>
              <c:otherwise><button class="day ${d.hoy ? 'today' : ''}" disabled aria-label="${d.etiqueta}">${d.numero}</button></c:otherwise>
            </c:choose>
          </c:forEach>
        </div>
        <div class="cal-legend"><span><i class="dot av"></i>Con horarios disponibles</span><span><i class="dot"></i>Sin disponibilidad</span></div>
        <c:if test="${diasDisponibles == 0}"><p class="sm muted center">No hay horarios disponibles este mes.</p></c:if>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="card bk-col" id="paso-horario" tabindex="-1" aria-labelledby="lbl-horario"><div class="step-lbl" id="lbl-horario"><span>3</span>Horario</div>
    <c:choose>
      <c:when test="${empty fecha}"><div class="placeholder">${empty servicio ? 'Primero elige un servicio.' : 'Elige un día del calendario.'}</div></c:when>
      <c:when test="${empty horas}"><p class="sm muted">${fechaTexto}</p><div class="placeholder">Ya no hay horarios libres este día.</div></c:when>
      <c:otherwise>
        <p class="sm muted">${fechaTexto}</p>
        <div class="slots" role="group" aria-label="Horarios disponibles">
          <c:forEach items="${horas}" var="h"><button type="button" class="slot" data-h="${h}" aria-pressed="false">${h}</button></c:forEach>
        </div>
        <form method="post" action="${ctx}/cliente/agendar" data-sin-carga>
          <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
          <input type="hidden" name="accion" value="resumen">
          <input type="hidden" name="fecha" value="${fecha}">
          <input type="hidden" name="hora" id="horaSel" value="">
          <c:choose>
            <c:when test="${repro}"><input type="hidden" name="reprogramar" value="${cita.id}"></c:when>
            <c:otherwise><input type="hidden" name="servicio" value="${servicio.id}"></c:otherwise>
          </c:choose>
          <button class="btn btn-primary btn-block" id="cont" type="submit" disabled data-off>Continuar</button>
          <p class="sm muted center" id="contAyuda">Elige un horario para continuar.</p>
        </form>
      </c:otherwise>
    </c:choose>
  </section>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
