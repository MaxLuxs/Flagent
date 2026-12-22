package com.flagent.openfeature;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.openfeature.sdk.ErrorCode;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.FeatureProvider;
import dev.openfeature.sdk.Metadata;
import dev.openfeature.sdk.ProviderEvaluation;
import dev.openfeature.sdk.Reason;
import dev.openfeature.sdk.Value;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Iterator;
import java.util.Map;

/**
 * OpenFeature provider that resolves flags with Flagent {@code POST /api/v1/evaluation}.
 */
public final class FlagentProvider implements FeatureProvider {

    private final String evaluationUrl;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final String bearerToken;

    /** @param baseUrl Flagent origin, with or without the {@code /api/v1} suffix */
    public FlagentProvider(String baseUrl) {
        this(baseUrl, null);
    }

    /**
     * @param baseUrl Flagent origin, with or without the {@code /api/v1} suffix
     * @param bearerToken optional JWT for servers that require auth on evaluation
     */
    public FlagentProvider(String baseUrl, String bearerToken) {
        String trimmed = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.evaluationUrl = trimmed.endsWith("/api/v1")
            ? trimmed + "/evaluation"
            : trimmed + "/api/v1/evaluation";
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.mapper = new ObjectMapper();
        this.bearerToken = bearerToken;
    }

    @Override
    public Metadata getMetadata() {
        return () -> "Flagent";
    }

    @Override
    public ProviderEvaluation<Boolean> getBooleanEvaluation(String key, Boolean defaultValue, EvaluationContext ctx) {
        EvalOutcome outcome = evaluate(key, ctx);
        if (outcome.error != null) {
            return error(defaultValue, outcome);
        }
        boolean value = outcome.variantKey != null;
        return ok(value, outcome);
    }

    @Override
    public ProviderEvaluation<String> getStringEvaluation(String key, String defaultValue, EvaluationContext ctx) {
        EvalOutcome outcome = evaluate(key, ctx);
        if (outcome.error != null) {
            return error(defaultValue, outcome);
        }
        String value = attachmentText(outcome, defaultValue);
        if (value == null && outcome.variantKey != null) {
            value = outcome.variantKey;
        }
        return ok(value != null ? value : defaultValue, outcome);
    }

    @Override
    public ProviderEvaluation<Integer> getIntegerEvaluation(String key, Integer defaultValue, EvaluationContext ctx) {
        EvalOutcome outcome = evaluate(key, ctx);
        if (outcome.error != null) {
            return error(defaultValue, outcome);
        }
        Integer value = attachmentNumber(outcome, defaultValue);
        return ok(value != null ? value : defaultValue, outcome);
    }

    @Override
    public ProviderEvaluation<Double> getDoubleEvaluation(String key, Double defaultValue, EvaluationContext ctx) {
        EvalOutcome outcome = evaluate(key, ctx);
        if (outcome.error != null) {
            return error(defaultValue, outcome);
        }
        Double value = attachmentDouble(outcome, defaultValue);
        return ok(value != null ? value : defaultValue, outcome);
    }

    @Override
    public ProviderEvaluation<Value> getObjectEvaluation(String key, Value defaultValue, EvaluationContext ctx) {
        EvalOutcome outcome = evaluate(key, ctx);
        if (outcome.error != null) {
            return error(defaultValue, outcome);
        }
        if (outcome.attachment == null || outcome.attachment.isNull()) {
            return ok(defaultValue, outcome);
        }
        return ok(new Value(outcome.attachment.toString()), outcome);
    }

    private EvalOutcome evaluate(String key, EvaluationContext ctx) {
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("flagKey", key);
            body.put("entityID", targetingKey(ctx));
            if (ctx != null) {
                ObjectNode entityContext = mapper.createObjectNode();
                Map<String, Value> values = ctx.asMap();
                if (values != null) {
                    for (Map.Entry<String, Value> entry : values.entrySet()) {
                        if (EvaluationContext.TARGETING_KEY.equals(entry.getKey())) {
                            continue;
                        }
                        entityContext.put(entry.getKey(), stringify(entry.getValue()));
                    }
                }
                if (!entityContext.isEmpty()) {
                    body.set("entityContext", entityContext);
                }
            }

            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(evaluationUrl))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            if (bearerToken != null && !bearerToken.isBlank()) {
                request.header("Authorization", "Bearer " + bearerToken);
            }

            HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return EvalOutcome.missing();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return EvalOutcome.http(response.statusCode());
            }
            JsonNode json = mapper.readTree(response.body());
            String variant = text(json.get("variantKey"));
            JsonNode attachment = json.get("variantAttachment");
            return EvalOutcome.ok(variant, attachment);
        } catch (Exception e) {
            return EvalOutcome.exception(e.getMessage());
        }
    }

    private static String targetingKey(EvaluationContext ctx) {
        if (ctx == null || ctx.getTargetingKey() == null || ctx.getTargetingKey().isBlank()) {
            return "anonymous";
        }
        return ctx.getTargetingKey();
    }

    private static String stringify(Value value) {
        if (value == null || value.isNull()) {
            return "";
        }
        if (value.isString()) {
            return value.asString();
        }
        if (value.isBoolean()) {
            return Boolean.toString(value.asBoolean());
        }
        if (value.isNumber()) {
            return value.asDouble().toString();
        }
        return value.toString();
    }

    private static String text(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value == null || value.isBlank() || "null".equals(value) ? null : value;
    }

    private static String attachmentText(EvalOutcome outcome, String defaultValue) {
        JsonNode node = firstAttachment(outcome);
        return node == null ? defaultValue : node.asText(defaultValue);
    }

    private static Integer attachmentNumber(EvalOutcome outcome, Integer defaultValue) {
        JsonNode node = firstAttachment(outcome);
        if (node == null || !node.isNumber() && !node.isTextual()) {
            return defaultValue;
        }
        try {
            return node.isNumber() ? node.intValue() : Integer.parseInt(node.asText());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static Double attachmentDouble(EvalOutcome outcome, Double defaultValue) {
        JsonNode node = firstAttachment(outcome);
        if (node == null || !node.isNumber() && !node.isTextual()) {
            return defaultValue;
        }
        try {
            return node.isNumber() ? node.doubleValue() : Double.parseDouble(node.asText());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static JsonNode firstAttachment(EvalOutcome outcome) {
        if (outcome.attachment == null || outcome.attachment.isNull() || !outcome.attachment.isObject()) {
            return null;
        }
        Iterator<JsonNode> values = outcome.attachment.elements();
        return values.hasNext() ? values.next() : null;
    }

    private static <T> ProviderEvaluation<T> ok(T value, EvalOutcome outcome) {
        String reason = outcome.variantKey == null ? Reason.DEFAULT.toString() : Reason.TARGETING_MATCH.toString();
        return ProviderEvaluation.<T>builder()
            .value(value)
            .variant(outcome.variantKey)
            .reason(reason)
            .build();
    }

    private static <T> ProviderEvaluation<T> error(T defaultValue, EvalOutcome outcome) {
        return ProviderEvaluation.<T>builder()
            .value(defaultValue)
            .reason(Reason.ERROR.toString())
            .errorCode(outcome.error)
            .errorMessage(outcome.message)
            .build();
    }

    private static final class EvalOutcome {
        final String variantKey;
        final JsonNode attachment;
        final ErrorCode error;
        final String message;

        private EvalOutcome(String variantKey, JsonNode attachment, ErrorCode error, String message) {
            this.variantKey = variantKey;
            this.attachment = attachment;
            this.error = error;
            this.message = message;
        }

        static EvalOutcome ok(String variantKey, JsonNode attachment) {
            return new EvalOutcome(variantKey, attachment, null, null);
        }

        static EvalOutcome missing() {
            return new EvalOutcome(null, null, ErrorCode.FLAG_NOT_FOUND, "flag not found");
        }

        static EvalOutcome http(int status) {
            return new EvalOutcome(null, null, ErrorCode.GENERAL, "HTTP " + status);
        }

        static EvalOutcome exception(String message) {
            return new EvalOutcome(null, null, ErrorCode.GENERAL, message);
        }
    }
}
