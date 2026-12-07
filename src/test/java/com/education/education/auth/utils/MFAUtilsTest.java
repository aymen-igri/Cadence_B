package com.education.education.auth.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MFAUtilsTest {

    @Test
    void generateSecretKey_shouldReturnNonEmptyBase32String() {
        String secret = MFAUtils.generateSecretKey();

        assertThat(secret).isNotNull();
        assertThat(secret).isNotEmpty();
        // Base32 uses A-Z and 2-7
        assertThat(secret).matches("[A-Z2-7]+");
    }

    @Test
    void generateQrUrl_shouldReturnValidOtpauthUrl() {
        String secret = "ABCDEFGHIJKLMNOP";
        String email = "user@example.com";

        String url = MFAUtils.generateQrUrl(secret, email);

        assertThat(url).isNotNull();
        assertThat(url).startsWith("otpauth://totp/");
        assertThat(url).contains("EducationApp:user@example.com");
        assertThat(url).contains("secret=" + secret);
        assertThat(url).contains("issuer=EducationApp");
    }

    @Test
    void generateQrUrl_withDifferentEmails_shouldContainEmail() {
        String secret = "SECRET123456";

        String url1 = MFAUtils.generateQrUrl(secret, "alice@example.com");
        String url2 = MFAUtils.generateQrUrl(secret, "bob@example.com");

        assertThat(url1).contains("alice@example.com");
        assertThat(url2).contains("bob@example.com");
        assertThat(url1).isNotEqualTo(url2);
    }
}