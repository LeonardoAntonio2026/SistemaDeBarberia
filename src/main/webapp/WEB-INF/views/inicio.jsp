<%@ include file="/WEB-INF/views/layout/header.jspf" %>
<section class="hero">
  <div><h1>Tu próximo corte, a un clic.</h1><p>Elige tu servicio, el día y la hora. Nosotros asignamos al barbero disponible.</p>
  <a class="btn btn-primary btn-lg" href="${ctx}${not empty yo ? '/cliente/agendar' : '/login'}">Agendar cita</a></div>
  <img src="${ctx}/assets/img/logo.png" alt="Barbería Nogal">
</section>
<section id="servicios" class="section"><h2>Servicios</h2>
  <div class="grid-cards">
    <c:forEach items="${servicios}" var="s">
      <div class="card svc-card"><div class="svc-ic"><ui:icon n="scissors"/></div><h3><c:out value="${s.nombre}"/></h3><p class="muted sm"><c:out value="${s.descripcion}"/></p><div class="svc-meta"><span><ui:icon n="clock"/> ${s.duracionMin} min</span><b>${s.precioTexto}</b></div></div>
    </c:forEach>
  </div>
</section>
<section id="barberos" class="section"><h2>Barberos</h2>
  <div class="grid-cards">
    <c:forEach items="${barberos}" var="e">
      <div class="card barber-card"><span class="avatar avatar-lg"><c:out value="${e.key.iniciales}"/></span><div><h3><c:out value="${e.key.nombre}"/></h3><p class="muted sm"><c:out value="${e.value}"/></p></div></div>
    </c:forEach>
  </div>
</section>
<section id="precios" class="section"><h2>Precios</h2>
  <div class="card"><table class="table"><thead><tr><th>Servicio</th><th>Duración</th><th class="r">Precio</th></tr></thead><tbody>
    <c:forEach items="${servicios}" var="s"><tr><td><c:out value="${s.nombre}"/></td><td>${s.duracionMin} min</td><td class="r"><b>${s.precioTexto}</b></td></tr></c:forEach>
  </tbody></table></div>
</section>
<section id="contacto" class="section"><h2>Contacto</h2>
  <div class="grid-cards">
    <div class="card contact"><span><ui:icon n="pin"/></span><div><b>Dirección</b><p class="muted sm">[Dirección de la barbería]</p></div></div>
    <div class="card contact"><span><ui:icon n="phone"/></span><div><b>Teléfono</b><p class="muted sm">[Teléfono de la barbería]</p></div></div>
    <div class="card contact"><span><ui:icon n="clockL"/></span><div><b>Horario</b><p class="muted sm">Lunes a sábado, 9:00 a 20:00</p></div></div>
  </div>
</section>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
