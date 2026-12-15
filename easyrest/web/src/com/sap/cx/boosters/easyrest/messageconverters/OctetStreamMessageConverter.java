/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.messageconverters;

import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractHttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class OctetStreamMessageConverter extends AbstractHttpMessageConverter<InputStream> {

    public OctetStreamMessageConverter() {
        super(MediaType.APPLICATION_OCTET_STREAM, MediaType.ALL);
    }

    @Override
    protected boolean supports(Class<?> aClass) {
        return InputStream.class.isAssignableFrom(aClass);
    }

    @Override
    protected InputStream readInternal(Class<? extends InputStream> aClass, HttpInputMessage httpInputMessage) throws IOException, HttpMessageNotReadableException {
        return httpInputMessage.getBody();
    }

    @Override
    protected void writeInternal(InputStream inputStream, HttpOutputMessage httpOutputMessage) throws IOException, HttpMessageNotWritableException {
        inputStream.transferTo(httpOutputMessage.getBody());
    }
}
