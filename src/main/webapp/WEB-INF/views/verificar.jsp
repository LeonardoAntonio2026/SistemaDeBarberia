<c:set var="modoAuth" value="${true}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>
      <div class="verify-ic"><ui:icon n="mail"/></div>
      <h1>Verifica tu correo</h1>
      <c:choose>
        <c:when test="${not empty correo}">
          <p class="muted">Enviamos un enlace de verificación a <b><c:out value="${correo}"/></b>. Ábrelo para activar tu cuenta y poder agendar.</p>
        </c:when>
        <c:otherwise>
          <p class="muted">Escribe el correo de tu cuenta y te enviaremos un nuevo enlace de verificación.</p>
        </c:otherwise>
      </c:choose>
      <div class="note"><ui:icon n="info"/><span>¿No te llegó o ya venció? Revisa tu carpeta de spam o solicita un enlace nuevo.</span></div>
      <form method="post" action="${ctx}/verificar" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <c:choose>
          <c:when test="${not empty correo}"><input type="hidden" name="correo" value="${fn:escapeXml(correo)}"></c:when>
          <c:otherwise>
            <div class="field"><label for="correo">Correo electrónico *</label><input id="correo" name="correo" type="email" required placeholder="tu@correo.com"></div>
          </c:otherwise>
        </c:choose>
        <button class="btn btn-primary center-btn" type="submit">Reenviar enlace</button>
      </form>
      <p class="center sm muted"><a href="${ctx}/login" class="link">Volver a iniciar sesión</a></p>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
