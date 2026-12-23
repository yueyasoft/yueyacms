package com.kaifa.cms.system.https;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Pattern;

import org.shredzone.acme4j.AccountBuilder;
import org.shredzone.acme4j.Authorization;
import org.shredzone.acme4j.Login;
import org.shredzone.acme4j.Order;
import org.shredzone.acme4j.Problem;
import org.shredzone.acme4j.Session;
import org.shredzone.acme4j.Status;
import org.shredzone.acme4j.challenge.Http01Challenge;
import org.shredzone.acme4j.exception.AcmeException;
import org.shredzone.acme4j.util.KeyPairUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;

/**
 * 向 Let's Encrypt 申请免费的 https 证书（90 天一张），申请到就存好并马上启用，不用重启。
 * 过程是通用的 ACME 协议，用 acme4j 这个库走：下单 → 对方来访问本站的一个地址确认域名是我们的
 * （见 AcmeChallenges）→ 交上新私钥对应的申请 → 取回证书。
 * 第一次申请时自动注册一个账号，账号的密钥存在证书文件夹里的 account.pem，以后一直用它。
 * 对方只会访问 80 端口，所以程序的 http 端口不是 80 时申请不了；用 IP 当域名的站点也申请不了。
 */
@Component
public class CertIssuer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CertIssuer.class);
    private static final String SERVER = "acme://letsencrypt.org";
    private static final String ACCOUNT_FILE = "account.pem";
    private static final int HTTP_PORT = 80;
    private static final int KEY_BITS = 2048;
    /** 每一步最多等对方多久 */
    private static final Duration TIMEOUT = Duration.ofSeconds(60);
    private static final Pattern IP = Pattern.compile("[0-9.]+");
    private static final int PEM_LINE_LENGTH = 64;

    private final CertStore certStore;
    private final HttpsServer httpsServer;
    private final AcmeChallenges challenges;
    private final Path accountFile;

    public CertIssuer(CertStore certStore, HttpsServer httpsServer, AcmeChallenges challenges,
            @Value("${cms.cert-dir}") String certDir) {
        this.certStore = certStore;
        this.httpsServer = httpsServer;
        this.challenges = challenges;
        this.accountFile = Path.of(certDir).toAbsolutePath().normalize().resolve(ACCOUNT_FILE);
    }

    /** 给这个域名申请一张证书并启用；原来有证书就换成新的。申请不下来就报错并说明原因，原来的证书不受影响 */
    public synchronized void issue(String domain) {
        if (IP.matcher(domain).matches()) {
            throw new BusinessException("用 IP 当域名的站点申请不了证书");
        }
        if (httpsServer.getHttpPort() != HTTP_PORT) {
            throw new BusinessException("程序的 http 端口是 " + httpsServer.getHttpPort() + "，不是 80，申请不了证书");
        }
        try {
            Login login = new AccountBuilder().agreeToTermsOfService().useKeyPair(accountKey())
                    .createLogin(new Session(SERVER));
            Order order = login.newOrder().domain(domain).create();
            for (Authorization authorization : order.getAuthorizations()) {
                prove(domain, authorization);
            }
            if (order.waitUntilReady(TIMEOUT) != Status.READY) {
                throw new BusinessException("申请证书失败：" + reason(order));
            }
            KeyPair key = KeyPairUtils.createKeyPair(KEY_BITS);
            order.execute(key);
            if (order.waitForCompletion(TIMEOUT) != Status.VALID) {
                throw new BusinessException("申请证书失败：" + reason(order));
            }
            StringWriter chain = new StringWriter();
            order.getCertificate().writeCertificate(chain);
            certStore.save(domain, chain.toString().getBytes(StandardCharsets.UTF_8), pem(key));
            httpsServer.certificateSaved(domain);
            LOGGER.info("{} 的证书申请好了", domain);
        } catch (AcmeException | IOException e) {
            LOGGER.error("申请 {} 的证书出错", domain, e);
            throw new BusinessException("申请证书失败：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("申请证书被打断了，请再试一次");
        }
    }

    /** 证明域名是我们的：把回答放好，叫对方来访问，等它确认完 */
    private void prove(String domain, Authorization authorization) throws AcmeException, InterruptedException {
        if (authorization.getStatus() == Status.VALID) {
            return;
        }
        Http01Challenge challenge = authorization.findChallenge(Http01Challenge.class)
                .orElseThrow(() -> new BusinessException("申请证书失败：对方不让用访问网址的办法确认域名"));
        challenges.put(challenge.getToken(), challenge.getAuthorization());
        try {
            challenge.trigger();
            if (authorization.waitForCompletion(TIMEOUT) != Status.VALID) {
                throw new BusinessException("域名确认没通过，请检查 " + domain + " 是不是解析到了这台服务器、外面能不能访问到 80 端口。"
                        + "对方的说法：" + challenge.getError().map(this::describe).orElse("没说原因"));
            }
        } finally {
            challenges.remove(challenge.getToken());
        }
    }

    /** 账号的密钥：有就读出来，没有就新做一个存好 */
    private KeyPair accountKey() throws IOException {
        if (Files.isRegularFile(accountFile)) {
            try (Reader reader = Files.newBufferedReader(accountFile, StandardCharsets.UTF_8)) {
                return KeyPairUtils.readKeyPair(reader);
            }
        }
        KeyPair key = KeyPairUtils.createKeyPair(KEY_BITS);
        try (Writer writer = Files.newBufferedWriter(accountFile, StandardCharsets.UTF_8)) {
            KeyPairUtils.writeKeyPair(key, writer);
        } catch (IOException e) {
            throw new UncheckedIOException("保存证书账号的密钥失败：" + accountFile, e);
        }
        return key;
    }

    /** 私钥写成文本格式（PEM，-----BEGIN PRIVATE KEY----- 开头），CertChecker 认这种 */
    private byte[] pem(KeyPair key) {
        String body = Base64.getMimeEncoder(PEM_LINE_LENGTH, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(key.getPrivate().getEncoded());
        return ("-----BEGIN PRIVATE KEY-----\n" + body + "\n-----END PRIVATE KEY-----\n")
                .getBytes(StandardCharsets.US_ASCII);
    }

    private String reason(Order order) {
        return order.getError().map(this::describe).orElse("对方没有在 " + TIMEOUT.toSeconds() + " 秒内办完");
    }

    private String describe(Problem problem) {
        return problem.getDetail().orElse(problem.toString());
    }
}
