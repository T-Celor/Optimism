package com.optimism.user.resource;

import com.optimism.user.entity.User;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    public static class LoginRequest {
        public String username;
        public String password;
    }

    public static class RegisterRequest {
        public String username;
        public String password;
    }

    @POST
    @Path("/register")
    @Transactional
    public Response register(RegisterRequest request) {
        if (request.username == null || request.username.trim().isEmpty()) {
            return Response.status(400).entity(Map.of("error", "Username is required")).build();
        }
        if (request.password == null || request.password.length() < 4) {
            return Response.status(400).entity(Map.of("error", "Password must be at least 4 characters")).build();
        }

        User existing = User.findByUsername(request.username);
        if (existing != null) {
            return Response.status(400).entity(Map.of("error", "Username already exists")).build();
        }

        User.add(request.username, request.password);
        User user = User.findByUsername(request.username);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.id);
        response.put("username", user.username);
        response.put("message", "Registration successful");

        return Response.ok(response).build();
    }

    @POST
    @Path("/login")
    @Transactional
    public Response login(LoginRequest request) {
        User user = User.findByUsername(request.username);

        if (user == null || !BcryptUtil.matches(request.password, user.password)) {
            return Response.status(401).entity(Map.of("error", "Invalid credentials")).build();
        }

        user.lastLogin = LocalDateTime.now();
        user.persist();

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.id);
        response.put("username", user.username);
        response.put("message", "Login successful");

        return Response.ok(response).build();
    }

    @GET
    @Path("/user/{userId}")
    public Response getUser(@PathParam("userId") Long userId) {
        User user = User.findById(userId);
        if (user == null) {
            return Response.status(404).entity(Map.of("error", "User not found")).build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.id);
        response.put("username", user.username);
        response.put("createdAt", user.createdAt.toString());
        response.put("lastLogin", user.lastLogin != null ? user.lastLogin.toString() : null);

        return Response.ok(response).build();
    }
}
