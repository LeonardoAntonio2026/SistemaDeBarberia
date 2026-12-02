<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head"><h1>Bloqueos</h1><p class="muted">Vacaciones, incapacidades, días libres o eventos. Los horarios bloqueados no se ofrecen a los clientes.</p></div>
<div class="two-col wide-right">
  <div class="card">
    <h3>Nuevo bloqueo</h3>
    <form method="post" action="${ctx}/admin/bloqueos" novalidate id="fb">
      <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="crear">
      <div class="field"><label for="bb">Barbero *</label><select id="bb" name="barbero" required><option value="">Selecciona…</option>
        <c:forEach items="${barberos}" var="b"><c:if test="${b.activo}"><option value="${b.id}" ${form.barbero eq b.id.toString() ? 'selected' : ''}><c:out value="${b.nombre}"/></option></c:if></c:forEach></select></div>
      <div class="form-grid">
        <div class="field"><label for="fi">Fecha inicio *</label><input type="date" id="fi" name="fechaInicio" min="${hoy}" required value="${fn:escapeXml(form.fechaInicio)}"></div>
        <div class="field"><label for="ff">Fecha fin *</label><input type="date" id="ff" name="fechaFin" min="${hoy}" required value="${fn:escapeXml(form.fechaFin)}"></div>
        <div class="field"><label for="hi">Hora inicio</label><input type="time" id="hi" name="horaInicio" step="1800" value="${fn:escapeXml(form.horaInicio)}"></div>
        <div class="field"><label for="hf">Hora fin</label><input type="time" id="hf" name="horaFin" step="1800" value="${fn:escapeXml(form.horaFin)}"></div>
      </div>
      <small class="hint">Deja las horas vacías para bloquear el día completo.</small>
      <div class="field"><label for="bm">Motivo</label><select id="bm" name="motivo">
        <c:forEach items="${motivos}" var="m"><option value="${m}" ${form.motivo eq m ? 'selected' : ''}>${m}</option></c:forEach></select></div>
      <button class="btn btn-primary btn-block" type="submit">Crear bloqueo</button>
    </form>
  </div>
  <div class="card">
    <form method="get" action="${ctx}/admin/bloqueos" class="row-between wrap gap" data-sin-carga><h3>Próximos bloqueos</h3>
      <select name="fbar" class="sm-select" data-auto><option value="">Todos los barberos</option>
        <c:forEach items="${barberos}" var="b"><option value="${b.id}" ${fbar eq b.id.toString() ? 'selected' : ''}><c:out value="${b.nombre}"/></option></c:forEach></select></form>
    <c:choose>
      <c:when test="${pagina.total == 0}"><div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>No hay bloqueos próximos</b></p></div></c:when>
      <c:otherwise>
        <div class="table-wrap"><table class="table"><thead><tr><th>Barbero</th><th>Fechas</th><th>Horario</th><th>Motivo</th><th></th></tr></thead>
          <tbody>
            <c:forEach items="${pagina.elementos}" var="b">
              <tr><td><c:out value="${b.barberoNombre}"/></td><td>${b.fechasTexto}</td><td>${b.horasTexto}</td><td><c:out value="${empty b.motivo ? '—' : b.motivo}"/></td>
                <td class="r"><form method="post" action="${ctx}/admin/bloqueos" class="inline-form" data-peligro data-titulo="Eliminar bloqueo" data-ok="Eliminar"
                      data-confirmar="Esos horarios volverán a estar disponibles para los clientes.">
                  <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="eliminar"><input type="hidden" name="id" value="${b.id}">
                  <button class="btn btn-outline-danger btn-sm" type="submit">Eliminar</button></form></td></tr>
            </c:forEach>
          </tbody></table></div>
        <%@ include file="/WEB-INF/views/layout/paginacion.jspf" %>
      </c:otherwise>
    </c:choose>
  </div>
</div>

<%-- Modal: el bloqueo choca con citas --%>
<c:if test="${not empty conflictos}">
<div class="modal-wrap" id="m-conf" hidden data-auto-open>
  <div class="modal modal-wide" role="dialog" aria-modal="true" aria-label="El bloqueo choca con citas">
    <div class="modal-head"><h3>El bloqueo choca con citas</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
    <div class="modal-body">
      <p class="muted">Estas ${fn:length(conflictos)} cita(s) confirmadas quedan dentro del bloqueo. Reasígnalas o cancélalas antes de continuar:</p>
      <ul class="conf-list">
        <c:forEach items="${conflictos}" var="c"><li><a class="link" href="${ctx}/admin/citas?id=${c.id}">${c.fechaCorta} · ${c.horaTexto}</a> — <c:out value="${c.servicioNombre}"/> · <c:out value="${c.clienteNombre}"/></li></c:forEach>
      </ul>
      <div class="note warn"><ui:icon n="alert"/><span>Si eliges cancelarlas, se registrará como motivo: "Bloqueo de agenda: <c:out value="${empty form.motivo ? 'Sin motivo' : form.motivo}"/>".</span></div>
    </div>
    <div class="modal-foot">
      <a class="btn btn-ghost" href="${ctx}/admin/citas?barbero=${fn:escapeXml(form.barbero)}&estado=CONFIRMADA">Revisar citas una por una</a>
      <form method="post" action="${ctx}/admin/bloqueos" class="inline-form">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="crear"><input type="hidden" name="cancelarConflictos" value="1">
        <c:forEach items="${['barbero','fechaInicio','fechaFin','horaInicio','horaFin','motivo']}" var="k"><input type="hidden" name="${k}" value="${fn:escapeXml(form[k])}"></c:forEach>
        <button class="btn btn-danger" type="submit">Cancelar citas y crear bloqueo</button>
      </form>
    </div>
  </div>
</div>
</c:if>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
