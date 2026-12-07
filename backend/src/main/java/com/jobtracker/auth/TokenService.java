package com.jobtracker.auth;

import com.jobtracker.user.User;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Creates signed JWTs. Checking them on each request is done by Spring Security (see SecurityConfig). */
@Service
public class TokenService {

    public static final String ISSUER = "job-tracker-api";

    private final JwtEncoder encoder;
    private final Duration expiry;

    public TokenService(JwtEncoder encoder, @Value("${app.jwt.expiry}") Duration expiry) {
        this.encoder = encoder;
        this.expiry = expiry;
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getId().toString()) // the user id; read back in controllers
                .issuedAt(now)
                .expiresAt(now.plus(expiry))
                .claim("email", user.getEmail())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
