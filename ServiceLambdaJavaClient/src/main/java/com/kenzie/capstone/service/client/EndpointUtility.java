package com.kenzie.capstone.service.client;

import com.amazonaws.services.apigateway.AmazonApiGateway;
import com.amazonaws.services.apigateway.AmazonApiGatewayClientBuilder;
import com.amazonaws.services.apigateway.model.GetRestApisRequest;
import com.amazonaws.services.apigateway.model.RestApi;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends HTTP requests to the deployed Lambda API.
 *
 * <p>The base URL comes from the {@code VIDEO_GAME_API_URL} environment variable when it is set.
 * Otherwise it is looked up once in API Gateway by stack name and then reused.
 */
public class EndpointUtility {
    private static final Pattern ENV_VAR = Pattern.compile("\\$\\{(\\w+)\\}|\\$(\\w+)");
    private static volatile String cachedApiEndpoint;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /** Status code and body of one HTTP call. */
    public record HttpResult(int statusCode, String body) {
        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }
    }

    /** URL-encodes one path segment. Spaces become %20, not +. */
    public static String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public HttpResult get(String endpoint) {
        return send(HttpRequest.newBuilder(uri(endpoint)).GET());
    }

    public HttpResult post(String endpoint, String data) {
        return send(HttpRequest.newBuilder(uri(endpoint))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(data)));
    }

    public HttpResult put(String endpoint, String data) {
        return send(HttpRequest.newBuilder(uri(endpoint))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(data)));
    }

    public HttpResult delete(String endpoint) {
        return send(HttpRequest.newBuilder(uri(endpoint)).DELETE());
    }

    private URI uri(String endpoint) {
        return URI.create(getApiEndpoint() + endpoint);
    }

    private HttpResult send(HttpRequest.Builder builder) {
        HttpRequest request = builder
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(30))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new HttpResult(response.statusCode(), response.body());
        } catch (IOException e) {
            throw new ApiGatewayException("Could not reach the video game API: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiGatewayException("Interrupted while calling the video game API", e);
        }
    }

    /** Base URL of the API, ending with a slash. */
    public static String getApiEndpoint() {
        String fromEnv = System.getenv("VIDEO_GAME_API_URL");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.endsWith("/") ? fromEnv : fromEnv + "/";
        }
        String endpoint = cachedApiEndpoint;
        if (endpoint == null) {
            synchronized (EndpointUtility.class) {
                if (cachedApiEndpoint == null) {
                    cachedApiEndpoint = lookUpApiEndpoint();
                }
                endpoint = cachedApiEndpoint;
            }
        }
        return endpoint;
    }

    private static String lookUpApiEndpoint() {
        String region = System.getenv("AWS_REGION");
        if (region == null) {
            region = "us-east-1";
        }
        String deploymentName = getStackName();

        AmazonApiGateway apiGatewayClient = AmazonApiGatewayClientBuilder.defaultClient();
        List<RestApi> apis = apiGatewayClient.getRestApis(new GetRestApisRequest().withLimit(500)).getItems();
        String endpointId = apis.stream()
                .filter(api -> deploymentName.equals(api.getName()))
                .map(RestApi::getId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Could not locate the API Gateway endpoint. Make sure that your API is deployed "
                                + "and that your AWS credentials are valid."));
        return "https://" + endpointId + ".execute-api." + region + ".amazonaws.com/Prod/";
    }

    public static String getStackName() {
        String deploymentName = System.getenv("CAPSTONE_SERVICE_STACK_DEV");
        if (deploymentName == null) {
            deploymentName = System.getenv("SERVICE_STACK_NAME");
        }
        if (deploymentName == null) {
            deploymentName = System.getenv("STACK_NAME");
        }
        if (deploymentName == null) {
            deploymentName = getEnvVarFromFile("CAPSTONE_SERVICE_STACK_DEV");
        }
        if (deploymentName == null) {
            throw new IllegalArgumentException("Could not find the deployment name in environment variables. "
                    + "Make sure that you have set up your environment variables using the setupEnvironment.sh script.");
        }
        return deploymentName;
    }

    /**
     * Returns the input with environment variable references expanded, for example $SOME_VAR or ${SOME_VAR}.
     */
    public static String resolveEnvVars(Map<String, String> envVars, String input) {
        if (input == null) {
            return null;
        }
        Matcher m = ENV_VAR.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String envVarName = m.group(1) == null ? m.group(2) : m.group(1);
            String envVarValue = envVars.get(envVarName);
            if (envVarValue == null) {
                throw new IllegalStateException("Environment variable " + envVarName
                        + " expected but not found or is null. Please set variable to a non-null value.");
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(envVarValue));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Reads one "export NAME=value" line and returns a copy of the map with it added. */
    public static Map<String, String> computeEnvVar(Map<String, String> envVars, String line) {
        String[] parts = line.trim().split("\\s+");
        Map<String, String> newVars = new HashMap<>(envVars);
        if (parts.length > 1) {
            String[] var = parts[1].split("=", 2);
            if (var.length > 1) {
                newVars.put(var[0], resolveEnvVars(envVars, var[1]));
            }
        }
        return newVars;
    }

    /**
     * Reads the export lines of a file found relative to the project root.
     * Throws IllegalArgumentException if the file is not found.
     */
    public static Map<String, String> getEnvVariablesFromFile(Map<String, String> envVars,
                                                              List<String> pathFromProjectRoot,
                                                              String filename) {
        Path path = Paths.get(".").normalize().toAbsolutePath().getParent();
        for (String pathPart : pathFromProjectRoot) {
            path = path.resolve(pathPart);
        }
        path = path.normalize().resolve(filename);

        Map<String, String> newEnvVars = new HashMap<>(envVars);
        try (BufferedReader reader = new BufferedReader(new FileReader(path.toFile(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("export ")) {
                    newEnvVars = computeEnvVar(newEnvVars, line);
                }
            }
        } catch (FileNotFoundException e) {
            throw new IllegalArgumentException("File " + path + " not found.", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return newEnvVars;
    }

    /** Looks up one variable from setupEnvironment.sh at the project root. */
    public static String getEnvVarFromFile(String envVarName) {
        return getEnvVariablesFromFile(System.getenv(), List.of(), "setupEnvironment.sh").get(envVarName);
    }
}
