package com.kaifa.cms.system.https;

import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kaifa.cms.system.log.OperateLogService;

/**
 * 证书自动续期：每天凌晨 3 点把有证书的域名过一遍，离到期不到 15 天的重新申请一张换上，不用重启。
 * 这次没申请下来的记进操作日志，原来的证书照常用，第二天再试。
 */
@Component
public class CertRenewer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CertRenewer.class);
    /** 归在站点管理菜单下 */
    private static final String MENU = "site";
    private static final int RENEW_DAYS = 15;

    private final CertStore certStore;
    private final CertIssuer certIssuer;
    private final OperateLogService operateLog;

    public CertRenewer(CertStore certStore, CertIssuer certIssuer, OperateLogService operateLog) {
        this.certStore = certStore;
        this.certIssuer = certIssuer;
        this.operateLog = operateLog;
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void renew() {
        Instant deadline = Instant.now().plus(RENEW_DAYS, ChronoUnit.DAYS);
        for (String domain : certStore.domains()) {
            try {
                X509Certificate certificate = certStore.certificate(domain);
                if (certificate == null) {
                    throw new IllegalStateException("证书文件读不出来");
                }
                if (certificate.getNotAfter().toInstant().isAfter(deadline)) {
                    continue;
                }
                certIssuer.issue(domain);
                operateLog.record(MENU, "自动续期 https 证书", domain);
            } catch (RuntimeException e) {
                LOGGER.error("{} 的证书自动续期出错", domain, e);
                operateLog.record(MENU, "自动续期 https 证书失败", domain + "：" + e.getMessage());
            }
        }
    }
}
