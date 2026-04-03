package com.optimism.user.resource;

import com.optimism.user.entity.User;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.NewCookie;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    public static class AuthRequest {
        public String username;
        public String password;
    }

    @POST
    @Path("/register")
    @Transactional
    public Response register(AuthRequest request) {
        // Temporarily disabled registration
        return Response.status(Response.Status.FORBIDDEN)
                .entity(Map.of("error", "Registration is currently disabled"))
                .build();
    }

    @POST
    @Path("/login")
    @Transactional
    public Response login(AuthRequest request) {
        User user = User.findByUsername(request.username);

        if (user == null || !BcryptUtil.matches(request.password, user.password)) {
            return Response.status(401).entity(Map.of("error", "Invalid credentials")).build();
        }

        user.lastLogin = LocalDateTime.now();
        user.persist();

        String token = generateToken(user);

        return Response.ok(Map.of(
            "userId", user.id,
            "username", user.username,
            "token", token,
            "message", "Login successful"
        )).cookie(createAuthCookie(token)).build();
    }

    private String generateToken(User user) {
        return Jwt.issuer("https://optimism.com")
                .upn(user.username)
                .groups(Set.of("USER"))
                .claim("userId", user.id)
                .expiresIn(3600 * 2) // 2 hours
                .sign();
    }

    private NewCookie createAuthCookie(String token) {
        return new NewCookie.Builder("jwt")
                .value(token)
                .path("/")
                .httpOnly(true)
                .maxAge(3600 * 24)
                .build();
    }

    @GET
    @Path("/user/{userId}")
    public Response getUser(@PathParam("userId") Long userId) {
        User user = User.findById(userId);
        if (user == null) {
            return Response.status(404).entity(Map.of("error", "User not found")).build();
        }

        return Response.ok(Map.of(
            "userId", user.id,
            "username", user.username,
            "role", user.role,
            "createdAt", user.createdAt.toString(),
            "lastLogin", user.lastLogin != null ? user.lastLogin.toString() : ""
        )).build();
    }
}
