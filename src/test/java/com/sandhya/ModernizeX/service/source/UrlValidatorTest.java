package com.sandhya.ModernizeX.service.source;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator(host -> new InetAddress[]{
            InetAddress.getByAddress(host, new byte[]{(byte) 140, 82, 121, 4})
    });

    @ParameterizedTest
    @ValueSource(strings = {
            "https://github.com/spring-projects/spring-petclinic",
            "https://github.com/org/repo.git",
            "ssh://git.example.com/team/repo.git"
    })
    void validateRemoteRepoUrl_shouldAllowSafePublicUrls(String url) {
        assertThatCode(() -> validator.validateRemoteRepoUrl(url)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "http://github.com/org/repo",
            "file:///C:/Users/repo",
            "ftp://example.com/repo.zip",
            "https://user:secret@github.com/org/repo",
            "https://localhost/repo.git",
            "https://sub.localhost/repo.git",
            "https://myservice.local/repo.git",
            "https://metadata.internal/repo.git",
            "https://127.0.0.1/repo.git",
            "https://0.0.0.0/repo.git",
            "https://10.0.0.5/repo.git",
            "https://172.16.0.1/repo.git",
            "https://192.168.1.50/repo.git",
            "https://169.254.169.254/latest/meta-data/",
            "https://100.64.0.1/repo.git",
            "https://[::1]/repo.git",
            "https://[fe80::1]/repo.git",
            "https://[fc00::1]/repo.git"
    })
    void validateRemoteRepoUrl_shouldBlockUnsafeSchemesAndSsrfTargets(String url) {
        assertThatThrownBy(() -> validator.validateRemoteRepoUrl(url))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validateRemoteRepoUrl_shouldBlockDnsResolutionToPrivateAddress() {
        UrlValidator dnsResolvingValidator = new UrlValidator(host -> new InetAddress[]{
                InetAddress.getByAddress(host, new byte[]{127, 0, 0, 1})
        });

        assertThatThrownBy(() -> dnsResolvingValidator.validateRemoteRepoUrl("https://evil-rebind.example.com/repo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("restricted network address");
    }
}
