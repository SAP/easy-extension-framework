package com.sap.cx.boosters.easy.easyspabackoffice.web.authentication;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTCreator;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.hybris.cockpitng.util.web.authorization.ResetConfigurationAuthenticationSuccessHandler;
import com.sap.cx.boosters.easy.easyspabackoffice.jwt.PemUtils;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.session.SessionService;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

import javax.annotation.Resource;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class EasyBackofficeResetConfigurationAuthenticationSuccessHandler extends ResetConfigurationAuthenticationSuccessHandler {

    private static final Logger LOG = Logger.getLogger(EasyBackofficeResetConfigurationAuthenticationSuccessHandler.class);

    @Resource
    private SessionService sessionService;

    @Resource
    private UserService userService;

    @Resource
    private ConfigurationService configurationService;

    private DefaultCookieSerializer jwtCookieSerializer;


    @Override
    public void onAuthenticationSuccess(final HttpServletRequest request, final HttpServletResponse response, final Authentication authentication) throws ServletException, IOException {
        // Create JWT Token for the logged in backoffice user
        String jwtToken = createBackofficeToken();
        LOG.info("Jwt Token Created " + jwtToken);
        LOG.info("Before Setting Cookie");
        jwtCookieSerializer.writeCookieValue(new CookieSerializer.CookieValue(request, response,
                jwtToken));
        LOG.info("After Setting Cookie");

        // Unless same domains are used and cookies can be shared, will have to rely on storing the jwt token in the session context
        sessionService.setAttribute("jwtToken-backoffice", jwtToken);

        super.onAuthenticationSuccess(request, response, authentication);
    }

    private String createBackofficeToken() {
        final String privateKeyPath = configurationService.getConfiguration().getString("easy.backoffice.jwt.private.key", "");
        final String publicKeyPath = configurationService.getConfiguration().getString("easy.backoffice.jwt.public.key", "");
        final String algorithm = configurationService.getConfiguration().getString("easy.core.jwt.algorithm", "RSA");
        final int expirySeconds = configurationService.getConfiguration().getInt("easy.backoffice.jwt.token.expiry", 86400);

        try {
            final PrivateKey priKey = PemUtils.readPrivateKeyFromFile(privateKeyPath, algorithm);
            final PublicKey pubKey = PemUtils.readPublicKeyFromFile(publicKeyPath, algorithm);
            if (priKey != null && pubKey != null) {
                final Algorithm rsa512 = Algorithm.RSA512((RSAPublicKey) pubKey, (RSAPrivateKey) priKey);
                final JWTCreator.Builder builder = JWT.create().withIssuer("easy");
                for (final Map.Entry<String, String> claim : getUserClaims((EmployeeModel) userService.getCurrentUser()).entrySet()) {
                    builder.withClaim(claim.getKey(), claim.getValue());
                }
                builder.withIssuedAt(Calendar.getInstance().getTime());
                final Date now = new Date();
                final Calendar c = Calendar.getInstance();
                c.setTime(now);
                c.add(Calendar.SECOND, expirySeconds);
                builder.withExpiresAt(c.getTime());

                return builder.sign(rsa512);
            }
        } catch (final JWTCreationException | IOException exception) {
            LOG.error("Invalid Signing configuration / Couldn't convert Claims.", exception);
        }
        return null;
    }

    protected Map<String, String> getUserClaims(final EmployeeModel employeeModel) {
        final Map<String, String> claims = new HashMap<>();

        claims.put("uid", employeeModel.getUid());
        claims.put("catalogversions", sessionService.getAttribute("catalogversions").toString());

        return claims;
    }

    public DefaultCookieSerializer getJwtCookieSerializer() {
        return jwtCookieSerializer;
    }

    public void setJwtCookieSerializer(final DefaultCookieSerializer jwtCookieSerializer) {
        this.jwtCookieSerializer = jwtCookieSerializer;
    }
}
