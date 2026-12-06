package com.learnf.attendance.util;

import com.learnf.attendance.exception.ApiException;
import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.io.ByteArrayInputStream;
import java.time.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class QrTokenServiceTest {
    private static final String SECRET="test-signing-secret-with-at-least-32-bytes";
    private MutableClock clock;
    private QrTokenService service;
    @BeforeEach void setup() { clock=new MutableClock(Instant.parse("2026-12-04T08:00:00Z")); service=new QrTokenService(SECRET,clock); }
    @Test void signedTokenAndRealQrRoundTrip() throws Exception {
        UUID id=UUID.randomUUID();
        var issued=service.issue(id);
        assertEquals(id,service.verify(issued.token()).sessionId());
        assertEquals(clock.instant().plusSeconds(30),issued.expiresAt());
        byte[] png=Base64.getDecoder().decode(service.imageDataUrl(issued.token()).split(",",2)[1]);
        var image=ImageIO.read(new ByteArrayInputStream(png));
        var decoded=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image))));
        assertEquals(issued.token(),decoded.getText());
        assertNotEquals(issued.token(),service.issue(id).token(),"Each generation has a fresh nonce");
    }
    @Test void tokenExpiresExactlyAtBoundary() {
        var issued=service.issue(UUID.randomUUID());
        clock.now=issued.expiresAt().minusMillis(1);
        assertDoesNotThrow(()->service.verify(issued.token()));
        clock.now=issued.expiresAt();
        assertEquals("QR_EXPIRED",assertThrows(ApiException.class,()->service.verify(issued.token())).code);
    }
    @Test void tamperingWrongSecretAndMalformedTokensFail() {
        var issued=service.issue(UUID.randomUUID());
        String tampered=issued.token().replaceFirst("v1","v2");
        assertEquals("INVALID_QR",assertThrows(ApiException.class,()->service.verify(tampered)).code);
        String[] parts=issued.token().split("\\.");
        parts[1]=UUID.randomUUID().toString();
        assertThrows(ApiException.class,()->service.verify(String.join(".",parts)));
        var other=new QrTokenService("different-secret-also-at-least-thirty-two-bytes",clock);
        assertThrows(ApiException.class,()->other.verify(issued.token()));
        for(String bad:List.of("","not-a-qr","v1.123.0.x.x","https://example.com"))
            assertEquals("INVALID_QR",assertThrows(ApiException.class,()->service.verify(bad)).code);
    }
    @Test void secretMustBeLongEnough() { assertThrows(IllegalArgumentException.class,()->new QrTokenService("short",clock)); }
    @Test void employeeIdsNormalizeCasingAndAllWhitespace() {
        assertEquals("DEMO-001",EmployeeIds.normalize(" de Mo-001 \t"));
        assertEquals("DEMO-001",EmployeeIds.normalize("\u00a0demo-001\u00a0"));
        assertThrows(ApiException.class,()->EmployeeIds.normalize(" "));
        assertThrows(ApiException.class,()->EmployeeIds.normalize("bad/id"));
    }
    static final class MutableClock extends Clock {
        Instant now;
        MutableClock(Instant now) { this.now=now; }
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
}
