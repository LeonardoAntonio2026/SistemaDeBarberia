<c:set var="modoAuth" value="${true}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
      <a href="${ctx}/login" class="icon-btn back" title="Volver"><ui:icon n="back"/></a>
      <h1>Restablecer contraseña</h1>
      <c:choose>
        <c:when test="${empty token}">
          <p class="muted">Escribe el correo de tu cuenta y te enviaremos un enlace para crear una nueva contraseña.</p>
          <form method="post" action="${ctx}/restablecer" novalidate>
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <div class="field ${not empty error ? 'has-error' : ''}"><label for="correo">Correo electrónico *</label>
              <input id="correo" name="correo" type="email" required placeholder="tu@correo.com">
              <c:if test="${not empty error}"><small class="field-err"><c:out value="${error}"/></small></c:if></div>
            <button class="btn btn-primary center-btn" type="submit">Enviar enlace</button>
            <p class="center sm muted"><a href="${ctx}/login" class="link">Volver a iniciar sesión</a></p>
          </form>
        </c:when>
        <c:otherwise>
          <p class="muted">Crea tu nueva contraseña.</p>
          <form method="post" action="${ctx}/restablecer" novalidate>
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="token" value="${fn:escapeXml(token)}">
            <div class="field"><label for="pwd">Nueva contraseña *</label>
              <div class="input-ic"><input id="pwd" name="password" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div>
              <small class="hint">Mínimo 8 caracteres, con letras y números.</small></div>
            <div class="field"><label for="pwdconf">Confirmar contraseña *</label>
              <div class="input-ic"><input id="pwdconf" name="confirmar" type="password" required placeholder="••••••••" autocomplete="new-password"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña"><ui:icon n="eye"/></button></div></div>
            <c:if test="${not empty error}"><div class="form-alert"><c:out value="${error}"/></div></c:if>
            <button class="btn btn-primary center-btn" type="submit">Guardar contraseña</button>
          </form>
        </c:otherwise>
      </c:choose>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
