package com.kaifa.cms.system.https;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import org.apache.tomcat.util.net.jsse.PEMFile;
import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;

/**
 * 检查上传的 https 证书能不能用：读得出来、私钥和证书是一对、没过期、是给这个域名的。
 * 读文件用的是服务器自带的读法（和它真正启用证书时用的一样），这里能读出来的，启用时就能读出来。
 * 认的是最常见的那种文本格式（PEM）：证书文件以 -----BEGIN CERTIFICATE----- 开头，
 * 私钥文件以 -----BEGIN PRIVATE KEY----- 或 -----BEGIN RSA PRIVATE KEY----- 开头，私钥不能带密码。
 */
@Component
public class CertChecker {

    /** 证书里"这张证书是给哪些名字的"那一项里，域名和 IP 这两种的编号 */
    private static final int NAME_DOMAIN = 2;
    private static final int NAME_IP = 7;
    private static final byte[] SAMPLE = "cms-certificate-check".getBytes(StandardCharsets.UTF_8);

    /** 读出证书文件里的第一张证书（站点自己的那张）。读不出来就报错 */
    public X509Certificate readCertificate(Path certFile) {
        try {
            List<X509Certificate> certificates = new PEMFile(certFile.toString()).getCertificates();
            if (certificates.isEmpty()) {
                throw new BusinessException("证书文件里没有证书。证书文件应该以 -----BEGIN CERTIFICATE----- 开头");
            }
            return certificates.get(0);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            throw new BusinessException("证书文件读不出来。请上传文本格式（PEM）的证书文件，"
                    + "一般叫 .pem 或 .crt，以 -----BEGIN CERTIFICATE----- 开头");
        }
    }

    /** 检查一对证书和私钥能不能给这个域名用，不能用就报错并说明原因 */
    public void check(String domain, Path certFile, Path keyFile) {
        X509Certificate certificate = readCertificate(certFile);
        PrivateKey key = readKey(keyFile);
        if (!matches(certificate, key)) {
            throw new BusinessException("私钥和证书不是一对，请确认两个文件是同一次申请得到的");
        }
        if (certificate.getNotAfter().before(new Date())) {
            throw new BusinessException("这张证书已经过期了，请重新申请");
        }
        List<String> names = names(certificate);
        if (names.stream().noneMatch(name -> covers(name, domain))) {
            throw new BusinessException("这张证书不是给 " + domain + " 的。它是给这些名字的："
                    + (names.isEmpty() ? "（证书里没写）" : String.join("、", names)));
        }
    }

    /** 证书是给哪些域名、IP 的 */
    public List<String> names(X509Certificate certificate) {
        List<String> names = new ArrayList<>();
        try {
            Collection<List<?>> entries = certificate.getSubjectAlternativeNames();
            if (entries != null) {
                for (List<?> entry : entries) {
                    int type = (Integer) entry.get(0);
                    if (type == NAME_DOMAIN || type == NAME_IP) {
                        names.add(entry.get(1).toString().toLowerCase(Locale.ROOT));
                    }
                }
            }
        } catch (CertificateParsingException e) {
            // 读不出来就当它没写
        }
        return names;
    }

    private PrivateKey readKey(Path keyFile) {
        try {
            PrivateKey key = new PEMFile(keyFile.toString()).getPrivateKey();
            if (key == null) {
                throw new BusinessException("私钥文件里没有私钥。私钥文件应该以 -----BEGIN PRIVATE KEY----- "
                        + "或 -----BEGIN RSA PRIVATE KEY----- 开头");
            }
            return key;
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            throw new BusinessException("私钥文件读不出来。请上传文本格式（PEM）的私钥文件，一般叫 .key，"
                    + "而且不能带密码");
        }
    }

    /** 用私钥签一段字，再用证书验一下，验得过就是一对 */
    private boolean matches(X509Certificate certificate, PrivateKey key) {
        String algorithm = switch (key.getAlgorithm()) {
            case "RSA" -> "SHA256withRSA";
            case "EC" -> "SHA256withECDSA";
            default -> null;
        };
        if (algorithm == null) {
            throw new BusinessException("不认识这种私钥（" + key.getAlgorithm() + "），请用 RSA 或 ECC 的证书");
        }
        try {
            Signature signer = Signature.getInstance(algorithm);
            signer.initSign(key);
            signer.update(SAMPLE);
            byte[] signed = signer.sign();
            Signature verifier = Signature.getInstance(algorithm);
            verifier.initVerify(certificate.getPublicKey());
            verifier.update(SAMPLE);
            return verifier.verify(signed);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    /** 证书里的一个名字管不管得到这个域名。*.example.com 管得到 www.example.com，管不到 example.com 和 a.b.example.com */
    private boolean covers(String name, String domain) {
        if (name.equals(domain)) {
            return true;
        }
        if (!name.startsWith("*.")) {
            return false;
        }
        int dot = domain.indexOf('.');
        return dot > 0 && domain.substring(dot).equals(name.substring(1));
    }
}
