<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<div class="page-head row-between wrap"><div><h1>Servicios</h1><p class="muted">La duración define cuántos espacios ocupa en la agenda.</p></div>
  <button class="btn btn-primary" data-open="m-serv" data-v-titulo-serv="Nuevo servicio" data-v-sid="" data-v-sn="" data-v-sd="" data-v-sp="" data-v-sx=""><ui:icon n="plus"/> Nuevo servicio</button></div>
<div class="card">
  <c:choose>
    <c:when test="${pagina.total == 0}"><div class="empty"><div class="empty-ic"><ui:icon n="cal"/></div><p><b>Aún no hay servicios registrados</b></p></div></c:when>
    <c:otherwise>
      <div class="table-wrap"><table class="table"><thead><tr><th>Servicio</th><th>Duración</th><th>Precio</th><th>Estado</th><th class="r">Acciones</th></tr></thead>
        <tbody>
          <c:forEach items="${pagina.elementos}" var="s">
            <tr><td><b><c:out value="${s.nombre}"/></b><br><small class="muted"><c:out value="${s.descripcion}"/></small></td><td>${s.duracionMin} min</td><td>${s.precioTexto}</td>
              <td><span class="badge ${s.activo ? 'badge-atendida' : 'badge-cancelada'}">${s.activo ? 'Activo' : 'Inactivo'}</span></td>
              <td class="r nowrap">
                <button class="btn btn-ghost btn-sm" data-open="m-serv" data-v-titulo-serv="Editar servicio" data-v-sid="${s.id}" data-v-sn="${fn:escapeXml(s.nombre)}"
                        data-v-sd="${s.duracionMin}" data-v-sp="${s.precioPlano}" data-v-sx="${fn:escapeXml(s.descripcion)}">Editar</button>
                <form method="post" action="${ctx}/admin/servicios" class="inline-form" ${s.activo ? 'data-peligro' : ''}
                      data-titulo="${s.activo ? 'Deshabilitar servicio' : 'Habilitar servicio'}" data-ok="${s.activo ? 'Deshabilitar' : 'Habilitar'}"
                      data-confirmar="&quot;${fn:escapeXml(s.nombre)}&quot; ${s.activo ? 'dejará de mostrarse a los clientes. Las citas ya agendadas se conservan.' : 'volverá a mostrarse a los clientes.'}">
                  <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="estado"><input type="hidden" name="id" value="${s.id}">
                  <button class="btn btn-sm ${s.activo ? 'btn-outline-danger' : 'btn-outline'}" type="submit">${s.activo ? 'Deshabilitar' : 'Habilitar'}</button>
                </form>
              </td></tr>
          </c:forEach>
        </tbody></table></div>
      <%@ include file="/WEB-INF/views/layout/paginacion.jspf" %>
    </c:otherwise>
  </c:choose>
</div>

<%-- Modal: nuevo / editar servicio (RF-14) --%>
<div class="modal-wrap" id="m-serv" hidden ${not empty form ? 'data-auto-open' : ''}>
  <form class="modal" method="post" action="${ctx}/admin/servicios" role="dialog" aria-modal="true" aria-label="Servicio" novalidate>
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="accion" value="guardar">
    <input type="hidden" name="id" id="sid" value="${form.id}">
    <div class="modal-head"><h3 id="titulo-serv">${empty form.id ? 'Nuevo servicio' : 'Editar servicio'}</h3><button type="button" class="icon-btn" data-close><ui:icon n="x"/></button></div>
    <div class="modal-body"><div class="form-grid">
      <div class="field span2 ${not empty errores.nombre ? 'has-error' : ''}"><label for="sn">Nombre *</label><input id="sn" name="nombre" required maxlength="60" value="${fn:escapeXml(form.nombre)}">
        <c:if test="${not empty errores.nombre}"><small class="field-err">${errores.nombre}</small></c:if></div>
      <div class="field ${not empty errores.duracion ? 'has-error' : ''}"><label for="sd">Duración (minutos) *</label><input id="sd" name="duracion" required inputmode="numeric" data-digits="3" value="${fn:escapeXml(form.duracion)}">
        <c:if test="${not empty errores.duracion}"><small class="field-err">${errores.duracion}</small></c:if></div>
      <div class="field ${not empty errores.precio ? 'has-error' : ''}"><label for="sp">Precio *</label><input id="sp" name="precio" required inputmode="decimal" placeholder="0.00" value="${fn:escapeXml(form.precio)}">
        <c:if test="${not empty errores.precio}"><small class="field-err">${errores.precio}</small></c:if></div>
      <div class="field span2 ${not empty errores.descripcion ? 'has-error' : ''}"><label for="sx">Descripción</label><textarea id="sx" name="descripcion" rows="2" maxlength="160"><c:out value="${form.descripcion}"/></textarea>
        <c:if test="${not empty errores.descripcion}"><small class="field-err">${errores.descripcion}</small></c:if></div>
    </div></div>
    <div class="modal-foot"><button type="button" class="btn btn-ghost" data-close>Cancelar</button><button class="btn btn-primary" type="submit">Guardar</button></div>
  </form>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
