<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head"><h1>Citas</h1><p class="muted">Todas las citas del sistema.</p></div>
<form method="get" action="${ctx}/admin/citas" class="card filters" data-sin-carga>
  <div class="field"><label for="fFecha">Fecha</label><input type="date" id="fFecha" name="fecha" value="${f.fecha}" data-auto></div>
  <div class="field"><label for="fBarbero">Barbero</label><select id="fBarbero" name="barbero" data-auto><option value="">Todos</option>
    <c:forEach items="${barberos}" var="b"><option value="${b.id}" ${f.barbero eq b.id.toString() ? 'selected' : ''}><c:out value="${b.nombre}"/></option></c:forEach></select></div>
  <div class="field"><label for="fCliente">Cliente</label><input id="fCliente" name="cliente" placeholder="Buscar por nombre" value="${fn:escapeXml(f.cliente)}" data-auto-texto></div>
  <div class="field"><label for="fServicio">Servicio</label><select id="fServicio" name="servicio" data-auto><option value="">Todos</option>
    <c:forEach items="${servicios}" var="s"><option value="${s.id}" ${f.servicio eq s.id.toString() ? 'selected' : ''}><c:out value="${s.nombre}"/></option></c:forEach></select></div>
  <div class="field"><label for="fEstado">Estado</label><select id="fEstado" name="estado" data-auto><option value="">Todos</option>
    <c:forEach items="${estados}" var="e"><option value="${e.nombre}" ${f.estado eq e.nombre ? 'selected' : ''}>${e.etiqueta}</option></c:forEach></select></div>
  <a class="btn btn-ghost btn-sm" href="${ctx}/admin/citas" style="margin-bottom:14px">Limpiar</a>
</form>
<div class="card">
  <c:choose>
    <c:when test="${pagina.total == 0}"><div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>No hay citas con esos filtros</b></p></div></c:when>
    <c:otherwise>
      <div class="table-wrap"><table class="table hover">
        <thead><tr><th>Cliente</th><th>Servicio</th><th>Barbero</th><th>Fecha</th><th>Hora</th><th>Estado</th><th></th></tr></thead>
        <tbody>
          <c:forEach items="${pagina.elementos}" var="c">
            <tr data-href="${ctx}/admin/citas?id=${c.id}">
              <td><c:out value="${c.clienteNombre}"/></td><td><c:out value="${c.servicioNombre}"/></td><td><c:out value="${c.barberoNombre}"/></td>
              <td>${c.fechaCorta}</td><td>${c.horaTexto}</td><td><span class="badge badge-${c.estado.css}">${c.estado.etiqueta}</span></td>
              <td class="r"><a class="link" href="${ctx}/admin/citas?id=${c.id}">Ver</a></td>
            </tr>
          </c:forEach>
        </tbody>
      </table></div>
      <%@ include file="/WEB-INF/views/layout/paginacion.jspf" %>
    </c:otherwise>
  </c:choose>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
