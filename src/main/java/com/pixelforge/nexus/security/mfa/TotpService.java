package com.pixelforge.nexus.security.mfa;

import dev.samstevens.totp.code.*;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static dev.samstevens.totp.util.Utils.getDataUriForImage;

@Slf4j
@Service
public class TotpService {

    @Value("${app.mfa.issuer}")
    private String issuer;

    public String generateSecret() {
        return new DefaultSecretGenerator(32).generate();
    }

    public String getQrDataUri(String email, String secret) throws QrGenerationException {
        QrData qrData = new QrData.Builder()
                .label(email)
                .secret(secret)
                .issuer(issuer)
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();

        var generator = new ZxingPngQrGenerator();
        byte[] bytes = generator.generate(qrData);
        return getDataUriForImage(bytes, generator.getImageMimeType());
    }

    public boolean verifyCode(String secret, String code) {
        try {
            var verifier = new DefaultCodeVerifier(
                    new DefaultCodeGenerator(), new SystemTimeProvider());
            return verifier.isValidCode(secret, code);
        } catch (Exception e) {
            log.warn("TOTP verification error: {}", e.getMessage());
            return false;
        }
    }
}
