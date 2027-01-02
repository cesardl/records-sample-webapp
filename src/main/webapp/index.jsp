<%--
Views should be stored under the WEB-INF folder so that
they are not accessible except through controller process.

This JSP is here to show the form at the root path, through
the dispatcher servlet, but should be the only JSP outside of WEB-INF.
--%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<jsp:forward page="/app/registration"/>
