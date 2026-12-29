package com.example.maintenance.security;

import com.example.maintenance.common.Result;
import com.example.maintenance.common.ResultCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 统一写 JSON 响应
 */
public final class ResponseUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ResponseUtil() {
    }

    public static void writeJson(HttpServletResponse response, int httpStatus, ResultCode resultCode) throws IOException {
        response.setStatus(httpStatus);
        response.setContentType("application/json;charset=UTF-8");
        Result<Void> result = Result.fail(resultCode);
        response.getWriter().write(MAPPER.writeValueAsString(result));
    }
}
