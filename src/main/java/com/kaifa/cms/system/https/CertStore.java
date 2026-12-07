package com.kaifa.cms.system.https;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.kaifa.cms.common.BusinessException;
import com.kaifa.cms.common.StringUtils;

/**
 * https 证书在硬盘上的存放。证书文件夹里每个开了 https 的站点一个子文件夹，名字就是站点的域名，
 * 里面两个文件：cert.pem（证书）和 key.pem（私钥）。有这两个文件就算这个站点开了 https。
 * 证书文件夹不在静态目录里，访客读不到。
 * 这里只管存、取、删，证书对不对由 CertChecker 检查。
 */
@Component
public class CertStore {

    private static final String CERT_FILE = "cert.pem";
    private static final String KEY_FILE = "key.pem";
    private static final String TEMP_SUFFIX = ".tmp";
    /** 子文件夹的名字只能是域名的样子，所以不可能读写到证书文件夹外面去 */
    private static final Pattern DOMAIN = Pattern.compile("[a-z0-9][a-z0-9.-]{0,80}");

    private final Path root;
    private final CertChecker checker;

    public CertStore(@Value("${cms.cert-dir}") String certDir, CertChecker checker) {
        this.root = Path.of(certDir).toAbsolutePath().normalize();
        this.checker = checker;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("无法创建证书文件夹：" + root, e);
        }
    }

    /** 这个域名的站点有没有证书（开没开 https） */
    public boolean exists(String domain) {
        return domain != null && DOMAIN.matcher(domain).matches()
                && Files.isRegularFile(folder(domain).resolve(CERT_FILE))
                && Files.isRegularFile(folder(domain).resolve(KEY_FILE));
    }

    /** 全部有证书的域名，按名字排好 */
    public List<String> domains() {
        try (Stream<Path> folders = Files.list(root)) {
            return folders.filter(Files::isDirectory)
                    .map(folder -> folder.getFileName().toString())
                    .filter(this::exists)
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("读取证书文件夹失败", e);
        }
    }

    /** 证书文件、私钥文件在硬盘上的位置 */
    public Path certFile(String domain) {
        return folder(domain).resolve(CERT_FILE);
    }

    public Path keyFile(String domain) {
        return folder(domain).resolve(KEY_FILE);
    }

    /** 这个域名现在用的证书；没有证书、或者文件坏了读不出来，返回 null */
    public X509Certificate certificate(String domain) {
        if (!exists(domain)) {
            return null;
        }
        try {
            return checker.readCertificate(certFile(domain));
        } catch (BusinessException e) {
            return null;
        }
    }

    /**
     * 给这个域名存上证书和私钥，原来有的话换掉。先存成临时文件检查一遍：读得出来、私钥和证书是一对、
     * 证书没过期、证书是给这个域名的。有一样不对就不存，原来的证书不受影响。
     */
    public void save(String domain, byte[] cert, byte[] key) {
        Path folder = folder(domain);
        Path tempCert = folder.resolve(CERT_FILE + TEMP_SUFFIX);
        Path tempKey = folder.resolve(KEY_FILE + TEMP_SUFFIX);
        try {
            Files.createDirectories(folder);
            Files.write(tempCert, cert);
            Files.write(tempKey, key);
            checker.check(domain, tempCert, tempKey);
            Files.move(tempCert, folder.resolve(CERT_FILE), StandardCopyOption.REPLACE_EXISTING);
            Files.move(tempKey, folder.resolve(KEY_FILE), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("保存证书失败：" + domain, e);
        } finally {
            StringUtils.deleteQuietly(tempCert);
            StringUtils.deleteQuietly(tempKey);
            StringUtils.deleteQuietly(folderIfEmpty(folder));
        }
    }

    /** 删掉这个域名的证书（关掉 https，或者站点被删除）。本来就没有也不算错 */
    public void delete(String domain) {
        if (domain == null || !DOMAIN.matcher(domain).matches()) {
            return;
        }
        Path folder = folder(domain);
        StringUtils.deleteQuietly(folder.resolve(CERT_FILE));
        StringUtils.deleteQuietly(folder.resolve(KEY_FILE));
        StringUtils.deleteQuietly(folderIfEmpty(folder));
    }

    private Path folder(String domain) {
        if (domain == null || !DOMAIN.matcher(domain).matches() || domain.contains("..")) {
            throw new IllegalArgumentException("域名不合规则：" + domain);
        }
        return root.resolve(domain);
    }

    /** 文件夹空了就返回它（好一起删掉），不空返回 null */
    private Path folderIfEmpty(Path folder) {
        if (!Files.isDirectory(folder)) {
            return null;
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.findAny().isPresent() ? null : folder;
        } catch (IOException e) {
            return null;
        }
    }
}
