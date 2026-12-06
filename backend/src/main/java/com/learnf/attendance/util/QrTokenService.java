package com.learnf.attendance.util;
import com.learnf.attendance.exception.ApiException;
import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
@Service
public class QrTokenService {
    public static final int VALID_SECONDS=30;
    private final byte[] secret;
    private final Clock clock;
    private final SecureRandom random=new SecureRandom();
    public record IssuedToken(String token, Instant expiresAt, Instant serverTime) {}
    public record VerifiedToken(UUID sessionId, Instant expiresAt) {}
    public QrTokenService(@Value("${app.qr-secret}") String secret, Clock clock) {
        this.secret=secret.getBytes(StandardCharsets.UTF_8); this.clock=clock;
        if (this.secret.length<32) throw new IllegalArgumentException("QR_SECRET must contain at least 32 bytes.");
    }
    public IssuedToken issue(UUID sessionId) {
        Instant now=clock.instant(); Instant expiry=now.plusSeconds(VALID_SECONDS);
        byte[] nonce=new byte[12]; random.nextBytes(nonce);
        String body="v1."+sessionId+"."+expiry.toEpochMilli()+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(nonce);
        return new IssuedToken(body+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(sign(body)),expiry,now);
    }
    public VerifiedToken verify(String token) {
        if (token==null || token.length()>1024) throw invalid();
        String[] parts=token.split("\\.",-1);
        if(parts.length!=5 || !parts[0].equals("v1") || !parts[3].matches("[A-Za-z0-9_-]{16}") || !parts[4].matches("[A-Za-z0-9_-]{43}")) throw invalid();
        try {
            String body=String.join(".",Arrays.copyOf(parts,4));
            if (!MessageDigest.isEqual(sign(body),Base64.getUrlDecoder().decode(parts[4]))) throw invalid();
            UUID id=UUID.fromString(parts[1]);
            if(!id.toString().equals(parts[1])) throw invalid();
            Instant expiry=Instant.ofEpochMilli(Long.parseLong(parts[2]));
            if(!clock.instant().isBefore(expiry)) throw new ApiException(HttpStatus.GONE,"QR_EXPIRED","This QR code has expired. Scan the trainer’s latest QR code.");
            return new VerifiedToken(id,expiry);
        } catch (IllegalArgumentException e) { throw invalid(); }
    }
    private byte[] sign(String body) {
        try { Mac mac=Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret,"HmacSHA256")); return mac.doFinal(body.getBytes(StandardCharsets.UTF_8)); }
        catch(GeneralSecurityException e) { throw new IllegalStateException("HMAC-SHA256 unavailable",e); }
    }
    public String imageDataUrl(String token) {
        try {
            var matrix=new MultiFormatWriter().encode(token,BarcodeFormat.QR_CODE,480,480,Map.of(EncodeHintType.MARGIN,4,EncodeHintType.ERROR_CORRECTION,ErrorCorrectionLevel.M));
            var output=new ByteArrayOutputStream(); MatrixToImageWriter.writeToStream(matrix,"PNG",output);
            return "data:image/png;base64,"+Base64.getEncoder().encodeToString(output.toByteArray());
        } catch(Exception e) { throw new IllegalStateException("Could not generate QR code",e); }
    }
    private ApiException invalid() { return new ApiException(HttpStatus.BAD_REQUEST,"INVALID_QR","This is not a valid LearnF attendance QR code."); }
}
