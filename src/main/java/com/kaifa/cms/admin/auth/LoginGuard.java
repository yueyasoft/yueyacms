package com.kaifa.cms.admin.auth;

import java.time.Duration;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

/**
 * 防止猜密码：记下每个 IP、每个账号输错密码的次数。输错过就要填验证码；同一个 IP 输错太多次就锁一段时间。
 * 账号本身不锁，免得别人故意输错把管理员锁在外面。次数记在内存里，最后一次输错后过了锁定时间自动清掉，程序重启也清零。
 * 程序直接对外、前面没有转发的服务器，所以用连接本身的 IP，不看请求头里自报的 IP（那个可以随便填）。
 */
@Component
public class LoginGuard {

    /** 最多记这么多个 IP 和账号，被人换着 IP 狂刷时内存也不会无限涨 */
    private static final long MAX_KEYS = 100_000;

    private final int captchaAfter;
    private final int maxFailures;
    private final Duration lockTime;
    private final Cache<String, Integer> ipFailures;
    private final Cache<String, Integer> accountFailures;

    public LoginGuard(@Value("${cms.login.captcha-after}") int captchaAfter,
            @Value("${cms.login.max-failures}") int maxFailures,
            @Value("${cms.login.lock-minutes}") int lockMinutes) {
        this.captchaAfter = captchaAfter;
        this.maxFailures = maxFailures;
        this.lockTime = Duration.ofMinutes(lockMinutes);
        this.ipFailures = Caffeine.newBuilder().expireAfterWrite(lockTime).maximumSize(MAX_KEYS).build();
        this.accountFailures = Caffeine.newBuilder().expireAfterWrite(lockTime).maximumSize(MAX_KEYS).build();
    }

    /** 这个 IP 还要等几分钟才能再试；没锁返回 0 */
    public long lockedMinutes(String ip) {
        if (count(ipFailures, ip) < maxFailures) {
            return 0;
        }
        Duration age = ipFailures.policy().expireAfterWrite()
                .flatMap(policy -> policy.ageOf(ip)).orElse(Duration.ZERO);
        long seconds = lockTime.minus(age).toSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }

    /** 这个 IP 或这个账号输错过（次数到了设置的数），登录要填验证码 */
    public boolean needCaptcha(String ip, String username) {
        return count(ipFailures, ip) >= captchaAfter || count(accountFailures, accountKey(username)) >= captchaAfter;
    }

    /** 输错一次密码 */
    public void failed(String ip, String username) {
        ipFailures.asMap().merge(ip, 1, Integer::sum);
        if (!username.isEmpty()) {
            accountFailures.asMap().merge(accountKey(username), 1, Integer::sum);
        }
    }

    /** 登录成功，这个 IP 和账号的次数清零 */
    public void succeeded(String ip, String username) {
        ipFailures.invalidate(ip);
        accountFailures.invalidate(accountKey(username));
    }

    private int count(Cache<String, Integer> failures, String key) {
        Integer count = failures.getIfPresent(key);
        return count == null ? 0 : count;
    }

    /** 账号不分大小写，和登录时查账号一样 */
    private String accountKey(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
