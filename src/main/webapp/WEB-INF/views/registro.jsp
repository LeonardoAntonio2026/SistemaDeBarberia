<c:set var="modoAuth" value="${true}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
      <a href="${ctx}/login" class="icon-btn back" title="Volver"><ui:icon n="back"/></a>
      <h1>Crea tu cuenta</h1>
      <p class="muted">Regístrate para reservar y consultar tus citas.</p>
      <form method="post" action="${ctx}/registro" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="field ${not empty errores.nombre ? 'has-error' : ''}"><label for="nombre">Nombre completo *</label>
          <input id="nombre" name="nombre" required placeholder="Ej. Jorge Ramírez" maxlength="80" autocomplete="name" value="${fn:escapeXml(form.nombre)}">
          <c:if test="${not empty errores.nombre}"><small class="field-err">${errores.nombre}</small></c:if></div>
        <div class="field ${not empty errores.correo ? 'has-error' : ''}"><label for="correo">Correo electrónico *</label>
          <input id="correo" name="correo" type="email" required placeholder="tu@correo.com" autocomplete="email" value="${fn:escapeXml(form.correo)}">
          <c:if test="${not empty errores.correo}"><small class="field-err">${errores.correo}</small></c:if></div>
        <div class="field ${not empty errores.password ? 'has-error' : ''}"><label for="pwd">Contraseña *</label>
          <div class="input-ic"><input id="pwd" name="password" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div>
          <small class="hint">Mínimo 8 caracteres, con letras y números.</small>
          <c:if test="${not empty errores.password}"><small class="field-err">${errores.password}</small></c:if></div>
        <div class="field ${not empty errores.confirmar ? 'has-error' : ''}"><label for="pwdconf">Confirmar contraseña *</label>
          <div class="input-ic"><input id="pwdconf" name="confirmar" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div>
          <c:if test="${not empty errores.confirmar}"><small class="field-err">${errores.confirmar}</small></c:if></div>
        <c:if test="${not empty error}"><div class="form-alert"><c:out value="${error}"/></div></c:if>
        <button class="btn btn-primary center-btn" type="submit">Crear cuenta</button>
        <p class="center sm muted">¿Ya tienes una cuenta? <a href="${ctx}/login" class="link">Inicia sesión</a></p>
      </form>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
