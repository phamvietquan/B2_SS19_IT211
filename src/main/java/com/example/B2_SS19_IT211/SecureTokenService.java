package com.example.B2_SS19_IT211;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

public class SecureTokenService {
    private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15;

    private Key getSigningKey() {
        String secretKeyEnv = System.getenv("JWT_SECRET_KEY");

        if (secretKeyEnv == null || secretKeyEnv.trim().isEmpty()) {
            System.err.println("[CẢNH BÁO] Biến môi trường JWT_SECRET_KEY chưa được cấu hình!");
            secretKeyEnv = "FallbackSecureKeyProvisional2026_EnsureItIsLongEnough!";
        }

        return Keys.hmacShaKeyFor(secretKeyEnv.getBytes());
    }

    public String generateAccessToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES);

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateShortLivedTokenForTesting(String username, long durationSeconds) {
        Instant now = Instant.now();
        Instant expiry = now.plus(durationSeconds, ChronoUnit.SECONDS);
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            System.out.println("-> [LOG BẢO MẬT] Token validation failed: " + e.getMessage());
            return false;
        }
    }

    public Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public static void main(String[] args) throws InterruptedException {
        SecureTokenService service = new SecureTokenService();
        String userAlice = "alice_trader";

        System.out.println("=================================================");
        System.out.println("KỊCH BẢN 1: KHỞI TẠO VÀ CHỨNG MINH THỜI GIAN TOKEN");
        System.out.println("=================================================");

        String validToken = service.generateAccessToken(userAlice);
        System.out.println("1. Sinh thành công Access Token hợp lệ.");

        Claims claims = service.getClaims(validToken);
        long durationMs = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        long durationMinutes = durationMs / (1000 * 60);

        System.out.println(" - Thời điểm phát hành: " + claims.getIssuedAt());
        System.out.println(" - Thời điểm hết hạn: " + claims.getExpiration());
        System.out.println(" - Thời gian sống tính toán: " + durationMinutes + " phút");

        if(durationMinutes == 15) {
            System.out.println("=> THÀNH CÔNG: Token được đặt chính xác 15 phút.");
        }

        System.out.println("\n=================================================");
        System.out.println("KỊCH BẢN 2: MÔ PHỎNG KẺ TẤN CÔNG GIẢ MẠO TOKEN");
        System.out.println("=================================================");

        String hackerSecretKey = "FakeAttackerSecretKeyThatIsWrongAndDifferent001";
        Key attackerKey = Keys.hmacShaKeyFor(hackerSecretKey.getBytes());

        String forgedToken = Jwts.builder()
                .setSubject("admin_boss")
                .setIssuedAt(new Date())
                .setExpiration(Date.from(Instant.now().plus(15, ChronoUnit.MINUTES)))
                .signWith(attackerKey, SignatureAlgorithm.HS256)
                .compact();

        System.out.println("2. Kẻ tấn công gửi Token giả mạo quyền Admin lên hệ thống...");
        boolean isForgedTokenAccepted = service.validateToken(forgedToken);
        System.out.println("=> KẾT QUẢ XÁC THỰC: " + (isForgedTokenAccepted ? "CHẤP NHẬN (LỖI NGUY HIỂM)" : "TỪ CHỐI (HỆ THỐNG AN TOÀN)"));

        System.out.println("\n=================================================");
        System.out.println("KỊCH BẢN 3: MÔ PHỎNG KIỂM TRA ĐÚNG HẠN HẾT HẠN (EXPIRATION)");
        System.out.println("=================================================");

        System.out.println("3. Tạo token thử nghiệm sống trong 3 giây...");
        String shortLivedToken = service.generateShortLivedTokenForTesting(userAlice, 3);

        System.out.println(" - Kiểm tra ngay lập tức: " + (service.validateToken(shortLivedToken) ? "Hợp lệ" : "Không hợp lệ"));

        System.out.println(" - Hệ thống ngủ đông 4 giây để vượt quá thời gian sống...");
        Thread.sleep(4000);

        System.out.println(" - Kiểm tra lại sau khi chờ đợi:");
        boolean isExpiredValidated = service.validateToken(shortLivedToken);
        System.out.println("=> KẾT QUẢ XÁC THỰC: " + (isExpiredValidated ? "Hợp lệ (LỖI RỒI)" : "Không hợp lệ (TOKEN ĐÃ HẾT HẠN ĐÚNG LUẬT)"));
        System.out.println("=================================================");
    }
}