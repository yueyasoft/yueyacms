package com.kaifa.cms.front;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.springframework.stereotype.Component;

import jakarta.servlet.AsyncContext;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 把文件的一段内容发给访客，发的时候不占着处理请求的线程，所以同时下载的人再多也不用排队：
 * http：交给 Tomcat 的 sendfile，由操作系统直接从硬盘发到网络，和 Tomcat 自带的 DefaultServlet 发大文件是同一个做法；
 * https：内容要加密，sendfile 用不了，改用 Servlet 标准的非阻塞写（WriteListener），网络能收多少就写多少；
 * 小文件一次就能写完，直接写。
 */
@Component
public class FileSender {

    /** Tomcat 说明这次请求能不能用 sendfile 的标记，和交给它发文件时要填的三样：文件、从哪发、发到哪（不含） */
    private static final String SENDFILE_SUPPORT = "org.apache.tomcat.sendfile.support";
    private static final String SENDFILE_FILE = "org.apache.tomcat.sendfile.filename";
    private static final String SENDFILE_START = "org.apache.tomcat.sendfile.start";
    private static final String SENDFILE_END = "org.apache.tomcat.sendfile.end";
    /** 不到这么大的文件直接写。和 Tomcat 的 DefaultServlet 一样是 48KB */
    private static final long SMALL_FILE_BYTES = 48 * 1024;
    private static final int BUFFER_BYTES = 32 * 1024;

    /** 发 file 里从 start 开始的 length 个字节。响应的状态、头、长度在调用之前已经设好 */
    public void send(HttpServletRequest request, HttpServletResponse response, Path file, long start, long length)
            throws IOException {
        if (length < SMALL_FILE_BYTES) {
            sendNow(response, file, start, length);
        } else if (Boolean.TRUE.equals(request.getAttribute(SENDFILE_SUPPORT))) {
            request.setAttribute(SENDFILE_FILE, file.toAbsolutePath().toString());
            request.setAttribute(SENDFILE_START, start);
            request.setAttribute(SENDFILE_END, start + length);
        } else {
            sendWithoutBlocking(request, response, file, start, length);
        }
    }

    private void sendNow(HttpServletResponse response, Path file, long start, long length) throws IOException {
        byte[] buffer = new byte[(int) length];
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            ByteBuffer target = ByteBuffer.wrap(buffer);
            long position = start;
            while (target.hasRemaining()) {
                int read = channel.read(target, position);
                if (read < 0) {
                    throw new IOException("文件比预想的短：" + file);
                }
                position += read;
            }
        }
        response.getOutputStream().write(buffer);
    }

    private void sendWithoutBlocking(HttpServletRequest request, HttpServletResponse response, Path file,
            long start, long length) throws IOException {
        FileChannel channel = FileChannel.open(file, StandardOpenOption.READ);
        AsyncContext async;
        ServletOutputStream output;
        try {
            channel.position(start);
            async = request.startAsync();
            // 大文件、慢网络要下很久，不限时间；访客断开时 Tomcat 会通知 onError
            async.setTimeout(0);
            output = response.getOutputStream();
        } catch (IOException | RuntimeException e) {
            channel.close();
            throw e;
        }
        output.setWriteListener(new WriteListener() {
            private final byte[] buffer = new byte[BUFFER_BYTES];
            private long remaining = length;
            private boolean finished;

            @Override
            public void onWritePossible() {
                try {
                    while (output.isReady()) {
                        if (remaining == 0) {
                            finish();
                            return;
                        }
                        int read = channel.read(ByteBuffer.wrap(buffer, 0, (int) Math.min(buffer.length, remaining)));
                        if (read < 0) {
                            throw new IOException("文件比预想的短：" + file);
                        }
                        output.write(buffer, 0, read);
                        remaining -= read;
                    }
                } catch (IOException | RuntimeException e) {
                    finish();
                }
            }

            @Override
            public void onError(Throwable throwable) {
                finish();
            }

            private void finish() {
                if (finished) {
                    return;
                }
                finished = true;
                try {
                    channel.close();
                } catch (IOException ignored) {
                    // 只读打开的文件，关不上也没有东西会丢
                }
                async.complete();
            }
        });
    }
}
