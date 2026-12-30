/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.util.http;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class EasyRestServletRequestWrapper extends HttpServletRequestWrapper {

	private final String body;
    
    public EasyRestServletRequestWrapper(HttpServletRequest request) throws IOException {
        this(request, 0);
    }

    /**
     * @param maxSize the largest body in bytes, 0 for no limit
     * @throws RequestBodyTooLargeException if the body is larger. No more than the limit is read.
     */
    public EasyRestServletRequestWrapper(final HttpServletRequest request, final int maxSize) throws IOException {
        super(request);
        if (maxSize > 0 && request.getContentLengthLong() > maxSize) {
            throw new RequestBodyTooLargeException(maxSize);
        }
        // A request without a length can also be too large
        final byte[] content = maxSize > 0 ? request.getInputStream().readNBytes(maxSize) : request.getInputStream().readAllBytes();
        if (maxSize > 0 && content.length == maxSize && request.getInputStream().read() != -1) {
            throw new RequestBodyTooLargeException(maxSize);
        }
        body = new String(content, StandardCharsets.UTF_8);
    }

    @Override
    public BufferedReader getReader() {
        return new BufferedReader(new InputStreamReader(this.getInputStream(), StandardCharsets.UTF_8));
    }
    
    @Override
    public ServletInputStream getInputStream() {
        final var byteArrayInputStream = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        return new ServletInputStream() {
            @Override
            public boolean isFinished() {
                return false;
            }

            @Override
            public boolean isReady() {
                return false;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                throw new UnsupportedOperationException("Not supported");
            }

            public int read() {
                return byteArrayInputStream.read();
            }
        };
    }   

    public String getBody() {
        return this.body;
    }
    
}
