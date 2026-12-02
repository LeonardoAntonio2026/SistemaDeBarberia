<c:set var="modoAuth" value="${true}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
      <a href="${ctx}/inicio" class="icon-btn back" title="Cancelar"><ui:icon n="back"/></a>
      <h1>Inicia sesión</h1>
      <p class="muted">Ingresa tu correo y contraseña para agendar tu cita.</p>
      <form method="post" action="${ctx}/login" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="field ${not empty errores.correo ? 'has-error' : ''}"><label for="correo">Correo electrónico *</label>
          <input id="correo" name="correo" type="email" required placeholder="tu@correo.com" autocomplete="email" value="${fn:escapeXml(correo)}">
          <c:if test="${not empty errores.correo}"><small class="field-err">${errores.correo}</small></c:if></div>
        <div class="field ${not empty errores.password ? 'has-error' : ''}"><label for="pwd">Contraseña *</label>
          <div class="input-ic"><input id="pwd" name="password" type="password" required placeholder="••••••••" autocomplete="current-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div>
          <c:if test="${not empty errores.password}"><small class="field-err">${errores.password}</small></c:if></div>
        <c:if test="${not empty error}">
          <div class="form-alert"><c:out value="${error}"/><c:if test="${sinVerificar}"> <a class="link" href="${ctx}/verificar?correo=${fn:escapeXml(correo)}">Verificar ahora</a></c:if></div>
        </c:if>
        <div class="row-end"><a href="${ctx}/restablecer" class="link">¿Olvidaste tu contraseña?</a></div>
        <button class="btn btn-primary btn-block-sm center-btn" type="submit">Iniciar sesión</button>
        <p class="center sm muted">¿No tienes una cuenta? <a href="${ctx}/registro" class="link">Regístrate aquí</a></p>
      </form>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
