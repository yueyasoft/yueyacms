package com.kaifa.cms.system.https;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.apache.catalina.LifecycleState;
import org.apache.catalina.connector.Connector;
import org.apache.coyote.http11.AbstractHttp11Protocol;
import org.apache.tomcat.util.net.SSLHostConfig;
import org.apache.tomcat.util.net.SSLHostConfigCertificate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.tomcat.TomcatConnectorCustomizer;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 程序自己对外提供 https，不靠别的软件转一道。
 * 平时的 http 端口是 server.port；这里另外开一个 https 端口（cms.https-port），
 * 访客用哪个域名来，就出示哪个站点的证书。证书在站点管理里申请（见 CertIssuer），存放见 CertStore。
 * 开了 https 的域名，http 来的会被跳到 https（见 HttpsRedirectFilter）。
 * 一张证书都没有时不开 https 端口；有了第一张才开，最后一张删了就关。
 * 用 IP 当域名的站点：浏览器用 IP 访问时不会说自己要找哪个域名，所以有这样的站点时，认不出域名的都出示它的证书。
 */
@Component
public class HttpsServer implements TomcatConnectorCustomizer {

    private static final Logger LOGGER = LoggerFactory.getLogger(HttpsServer.class);
    private static final Pattern IP = Pattern.compile("[0-9.]+");
    /** 删证书以后隔多久再动 https 端口：让正在回应的这次请求先走完（它可能就是从 https 进来的） */
    private static final long RELOAD_DELAY_MILLIS = 1000;

    private final CertStore certStore;
    private final int httpPort;
    private final int httpsPort;
    /** 平时那个 http 端口，新开的 https 端口挂在和它同一个服务下面 */
    private Connector httpConnector;
    /** 现在开着的 https 端口；没开时为 null */
    private Connector httpsConnector;
    /** https 端口没开成的原因（多半是端口被别的程序占着）；没有问题时为 null */
    private String problem;
    /** 现在 https 端口上出示得了证书的域名；端口没开时是空的。每个请求都要查，所以放在内存里 */
    private volatile Set<String> served = Set.of();

    public HttpsServer(CertStore certStore, @Value("${server.port}") int httpPort,
            @Value("${cms.https-port}") int httpsPort) {
        this.certStore = certStore;
        this.httpPort = httpPort;
        this.httpsPort = httpsPort;
    }

    /** 程序启动、建 http 端口时会经过这里，把它记下来 */
    @Override
    public synchronized void customize(Connector connector) {
        if (httpConnector == null) {
            httpConnector = connector;
        }
    }

    /** 程序启动好以后：有证书就把 https 端口开起来 */
    @EventListener(ApplicationReadyEvent.class)
    public synchronized void openAtStartup() {
        open();
    }

    /** 某个域名的证书存好了（新申请或者换新的）：马上生效，不用重启 */
    public synchronized void certificateSaved(String domain) {
        if (httpsConnector == null) {
            open();
            return;
        }
        try {
            AbstractHttp11Protocol<?> protocol = protocolOf(httpsConnector);
            protocol.addSslHostConfig(hostConfig(domain), true);
            protocol.setDefaultSSLHostConfigName(defaultDomain(certStore.domains()));
            Set<String> domains = new HashSet<>(served);
            domains.add(domain);
            served = Set.copyOf(domains);
        } catch (RuntimeException e) {
            LOGGER.error("启用 {} 的证书出错", domain, e);
            problem = "启用 " + domain + " 的证书时出错：" + e.getMessage();
        }
    }

    /** 某个域名的证书删掉了：稍等一下再把 https 端口按剩下的证书重开一遍（一张都不剩就关掉） */
    public void certificateDeleted() {
        Thread reload = new Thread(() -> {
            try {
                Thread.sleep(RELOAD_DELAY_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            reopen();
        }, "https-reload");
        reload.setDaemon(true);
        reload.start();
    }

    /** 这个域名现在能不能用 https 访问（http 来的要不要跳过去） */
    public boolean serves(String domain) {
        return served.contains(domain);
    }

    /** https 端口现在是不是开着 */
    public synchronized boolean isOpen() {
        return httpsConnector != null;
    }

    /** https 端口没开成的原因；没有问题返回 null */
    public synchronized String getProblem() {
        return problem;
    }

    public int getHttpPort() {
        return httpPort;
    }

    public int getHttpsPort() {
        return httpsPort;
    }

    private synchronized void reopen() {
        close();
        open();
    }

    private void close() {
        if (httpsConnector == null) {
            return;
        }
        try {
            httpConnector.getService().removeConnector(httpsConnector);
            httpsConnector.destroy();
        } catch (Exception e) {
            LOGGER.error("关闭 https 端口出错", e);
        }
        httpsConnector = null;
        served = Set.of();
    }

    /** 按现有的证书开 https 端口。没有证书就不开；开不成把原因记下来，http 照常用 */
    private void open() {
        problem = null;
        List<String> domains = certStore.domains();
        if (domains.isEmpty()) {
            return;
        }
        if (httpConnector == null) {
            problem = "程序没有找到自己的 http 端口，https 开不了";
            LOGGER.error(problem);
            return;
        }
        Connector connector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        connector.setPort(httpsPort);
        connector.setScheme("https");
        connector.setSecure(true);
        connector.setMaxPostSize(httpConnector.getMaxPostSize());
        try {
            AbstractHttp11Protocol<?> protocol = protocolOf(connector);
            // 同时能连多少人、能处理多少请求，和 http 端口用同一套设置（server.tomcat 下面那几项）
            AbstractHttp11Protocol<?> http = protocolOf(httpConnector);
            protocol.setMaxConnections(http.getMaxConnections());
            protocol.setMaxThreads(http.getMaxThreads());
            protocol.setMinSpareThreads(http.getMinSpareThreads());
            protocol.setAcceptCount(http.getAcceptCount());
            protocol.setSSLEnabled(true);
            for (String domain : domains) {
                protocol.addSslHostConfig(hostConfig(domain));
            }
            protocol.setDefaultSSLHostConfigName(defaultDomain(domains));
            httpConnector.getService().addConnector(connector);
            if (connector.getState() != LifecycleState.STARTED) {
                throw new IllegalStateException("端口没有开起来");
            }
            httpsConnector = connector;
            served = Set.copyOf(domains);
            LOGGER.info("https 端口 {} 已打开，有证书的域名：{}", httpsPort, domains);
        } catch (Exception e) {
            LOGGER.error("打开 https 端口 {} 出错", httpsPort, e);
            problem = "https 端口 " + httpsPort + " 打不开，多半是被别的程序占着。http 不受影响";
            try {
                httpConnector.getService().removeConnector(connector);
                connector.destroy();
            } catch (Exception ignored) {
                // 本来就没开起来，收不干净也不影响什么
            }
        }
    }

    /** 一个域名的证书设置 */
    private SSLHostConfig hostConfig(String domain) {
        SSLHostConfig config = new SSLHostConfig();
        config.setHostName(domain);
        SSLHostConfigCertificate certificate = new SSLHostConfigCertificate(config,
                SSLHostConfigCertificate.Type.UNDEFINED);
        certificate.setCertificateFile(certStore.certFile(domain).toString());
        certificate.setCertificateKeyFile(certStore.keyFile(domain).toString());
        config.addCertificate(certificate);
        return config;
    }

    /** 认不出访客要找哪个域名时出示谁的证书：有用 IP 当域名的站点就用它的，没有就用排在最前面的 */
    private String defaultDomain(List<String> domains) {
        return domains.stream().filter(domain -> IP.matcher(domain).matches()).findFirst().orElse(domains.get(0));
    }

    private AbstractHttp11Protocol<?> protocolOf(Connector connector) {
        return (AbstractHttp11Protocol<?>) connector.getProtocolHandler();
    }
}
