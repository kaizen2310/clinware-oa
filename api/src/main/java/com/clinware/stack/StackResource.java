package com.clinware.stack;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * REST API for the stack. Implements the full contract in README.md.
 */
@Singleton
@Path("/api/stack")
@Produces(MediaType.APPLICATION_JSON)
public class StackResource {

    private static final Pattern CANONICAL_DECIMAL = Pattern.compile("\\A(0|-?[1-9][0-9]*)\\z");

    private final MinStack stack = new MinStack();

    @Inject
    ObjectMapper objectMapper;

    @GET
    public StackState state() {
        return StackState.of(stack);
    }

    @POST
    @Path("/push")
    public Response push(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return invalidValue("Request body is required");
        }

        JsonNode root;
        try {
            root = objectMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(rawBody);
        } catch (JsonProcessingException e) {
            return invalidValue("Request body must be valid JSON");
        }

        if (root == null || !root.isObject()) {
            return invalidValue("Request body must be a JSON object");
        }

        JsonNode valueNode = root.get("value");
        if (valueNode == null || valueNode.isNull()) {
            return invalidValue("Missing 'value' field");
        }
        if (!valueNode.isTextual()) {
            return invalidValue("'value' must be a JSON string");
        }

        String text = valueNode.asText();
        if (!CANONICAL_DECIMAL.matcher(text).matches()) {
            return invalidValue("'value' must be a canonical decimal integer string");
        }

        long parsed;
        try {
            parsed = Long.parseLong(text);
        } catch (NumberFormatException e) {
            return invalidValue("'value' is outside the signed 64-bit integer range");
        }

        StackState snapshot;
        synchronized (stack) {
            stack.push(parsed);
            snapshot = StackState.of(stack);
        }
        return Response.ok(snapshot).build();
    }

    @POST
    @Path("/pop")
    public Response pop() {
        long popped;
        StackState state;
        synchronized (stack) {
            if (stack.isEmpty()) {
                return stackEmpty("Cannot pop: the stack is empty");
            }
            popped = stack.pop();
            state = StackState.of(stack);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("popped", Long.toString(popped));
        body.put("state", state);
        return Response.ok(body).build();
    }

    @GET
    @Path("/peek")
    public Response peek() {
        long value;
        synchronized (stack) {
            if (stack.isEmpty()) {
                return stackEmpty("Cannot peek: the stack is empty");
            }
            value = stack.peek();
        }
        return Response.ok(Map.of("value", Long.toString(value))).build();
    }

    @GET
    @Path("/min")
    public Response min() {
        long value;
        synchronized (stack) {
            if (stack.isEmpty()) {
                return stackEmpty("Cannot get min: the stack is empty");
            }
            value = stack.min();
        }
        return Response.ok(Map.of("value", Long.toString(value))).build();
    }

    @DELETE
    public StackState clear() {
        synchronized (stack) {
            stack.clear();
            return StackState.of(stack);
        }
    }

    private Response invalidValue(String message) {
        return errorResponse(Response.Status.BAD_REQUEST, "INVALID_VALUE", message);
    }

    private Response stackEmpty(String message) {
        return errorResponse(Response.Status.CONFLICT, "STACK_EMPTY", message);
    }

    private Response errorResponse(Response.Status status, String code, String message) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", code);
        body.put("message", message);
        return Response.status(status).entity(body).build();
    }
}
