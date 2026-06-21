package com.example.crmopenapi.gateway;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {

    private final long maxBodyBytes;
    private byte[] cachedBody;

    private CachedBodyHttpServletRequest(HttpServletRequest request, long maxBodyBytes) {
        super(request);
        this.maxBodyBytes = maxBodyBytes;
    }

    public static CachedBodyHttpServletRequest wrap(HttpServletRequest request, long maxBodyBytes) {
        return new CachedBodyHttpServletRequest(request, maxBodyBytes);
    }

    public byte[] getCachedBody() {
        try {
            return body().clone();
        } catch (RequestBodyTooLargeIOException ex) {
            throw new RequestBodyTooLargeException();
        } catch (IOException ex) {
            throw new OpenApiAuthenticationException("Request Body Unreadable");
        }
    }

    public String getCachedBodyAsString() {
        return new String(getCachedBody(), StandardCharsets.UTF_8);
    }

    @Override
    public ServletInputStream getInputStream() throws IOException {
        ByteArrayInputStream input = new ByteArrayInputStream(body());
        return new ServletInputStream() {
            @Override
            public boolean isFinished() {
                return input.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                throw new UnsupportedOperationException("Async body reads are not supported for cached requests");
            }

            @Override
            public int read() {
                return input.read();
            }
        };
    }

    @Override
    public BufferedReader getReader() throws IOException {
        return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
    }

    @Override
    public int getContentLength() {
        return cachedBody == null ? super.getContentLength() : cachedBody.length;
    }

    @Override
    public long getContentLengthLong() {
        return cachedBody == null ? super.getContentLengthLong() : cachedBody.length;
    }

    private synchronized byte[] body() throws IOException {
        if (cachedBody == null) {
            cachedBody = readBody(super.getInputStream(), maxBodyBytes);
        }
        return cachedBody;
    }

    private static byte[] readBody(InputStream input, long maxBodyBytes) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > maxBodyBytes) {
                throw new RequestBodyTooLargeIOException();
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    static final class RequestBodyTooLargeIOException extends IOException {
    }
}
