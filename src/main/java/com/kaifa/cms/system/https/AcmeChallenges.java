package com.kaifa.cms.system.https;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 申请证书时证明"域名是我的"用的地址。发证书的机构给一个口令，然后自己来访问
 * http://域名/.well-known/acme-challenge/口令，这里把约好的那段回答发给它。
 * 回答只在申请的那一会儿放在内存里，申请完就拿掉；平时这个地址什么都没有。
 */
@RestController
public class AcmeChallenges {

    /** 口令 → 要回答的内容 */
    private final Map<String, String> answers = new ConcurrentHashMap<>();

    void put(String token, String answer) {
        answers.put(token, answer);
    }

    void remove(String token) {
        answers.remove(token);
    }

    @GetMapping("/.well-known/acme-challenge/{token}")
    public ResponseEntity<String> answer(@PathVariable String token) {
        String answer = answers.get(token);
        if (answer == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(answer);
    }
}
