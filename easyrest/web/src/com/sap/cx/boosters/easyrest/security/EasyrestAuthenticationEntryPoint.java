package com.sap.cx.boosters.easyrest.security;

import com.google.gson.JsonObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class EasyrestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    public static final String AUTH_FAILURE_MESSAGE = "Not authenticated";

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpStatus.UNAUTHORIZED.value());

        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("message", AUTH_FAILURE_MESSAGE);

        response.getWriter().write(jsonObject.toString());
    }
}
