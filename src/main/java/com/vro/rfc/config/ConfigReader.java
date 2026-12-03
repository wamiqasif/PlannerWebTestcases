package com.vro.rfc.config;

import com.vro.rfc.constants.FrameworkConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Reads src/test/resources/config.properties (test classpath). Resolution order:
 * -D system property (command-line override) &gt; properties file &gt; hardcoded default.
 * For env-style secrets ({@link #getEnvOrDotenv}): -D property &gt; OS env var &gt; project-root
 * .env file &gt; config.properties.
 * Values shaped like ${ENV_VAR} are resolved from the environment - this is how
 * credentials stay out of the properties file and out of git.
 */
public final class ConfigReader {

    private static final Logger logger = LoggerFactory.getLogger(ConfigReader.class);
    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream in = ConfigReader.class.getClassLoader()
                .getResourceAsStream(FrameworkConstants.CONFIG_FILE)) {
            if (in == null) {
                throw new IllegalStateException(
                        FrameworkConstants.CONFIG_FILE + " not found on classpath (expected under src/test/resources)");
            }
            PROPERTIES.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + FrameworkConstants.CONFIG_FILE, e);
        }
    }

    private static final Map<String, String> DOTENV = loadDotenv();

    private ConfigReader() {
    }

    /** Parses project-root .env (KEY=VALUE, '#' comments, optional 'export ', quotes stripped). Missing file is ignored. Values are never logged. */
    private static Map<String, String> loadDotenv() {
        Map<String, String> map = new HashMap<>();
        Path file = Paths.get(System.getProperty("user.dir"), ".env");
        if (!Files.isRegularFile(file)) {
            return map;
        }
        try {
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("export ")) line = line.substring(7).trim();
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                if (val.length() >= 2 && (val.startsWith("'") && val.endsWith("'")
                        || val.startsWith("\"") && val.endsWith("\""))) {
                    val = val.substring(1, val.length() - 1);
                }
                map.put(key, val);
            }
        } catch (IOException | RuntimeException e) {
            // silently ignore unreadable .env; never log contents
        }
        return map;
    }

    /**
     * Resolves a secret/setting: -D system property (same name) > OS env var > .env file.
     * Returns null when none is set/non-empty.
     */
    public static String getEnvOrDotenv(String name) {
        String v = System.getProperty(name);
        if (v == null || v.isEmpty()) v = System.getenv(name);
        if (v == null || v.isEmpty()) v = DOTENV.get(name);
        return (v == null || v.isEmpty()) ? null : v;
    }

    public static String getBaseUrl() {
        return getProperty("base.url", FrameworkConstants.DEFAULT_BASE_URL);
    }

    public static String getBrowser() {
        return System.getProperty("browser", getProperty("browser", "chrome"));
    }

    public static boolean isHeadless() {
        return Boolean.parseBoolean(System.getProperty("headless", getProperty("headless", "false")));
    }

    public static String getUsername() {
        return resolveEnv(getProperty("username", ""));
    }

    public static String getPassword() {
        return resolveEnv(getProperty("password", ""));
    }

    public static int getExplicitWait() {
        return Integer.parseInt(getProperty("explicit.wait",
                String.valueOf(FrameworkConstants.DEFAULT_EXPLICIT_WAIT_SECONDS)));
    }

    public static int getPageLoadTimeout() {
        return Integer.parseInt(getProperty("page.load.timeout",
                String.valueOf(FrameworkConstants.DEFAULT_PAGE_LOAD_TIMEOUT_SECONDS)));
    }

    public static String getProperty(String key, String defaultValue) {
        return PROPERTIES.getProperty(key, defaultValue);
    }

    private static String resolveEnv(String rawValue) {
        if (rawValue != null && rawValue.startsWith("${") && rawValue.endsWith("}")) {
            String envVar = rawValue.substring(2, rawValue.length() - 1);
            String envValue = getEnvOrDotenv(envVar);
            if (envValue == null || envValue.isEmpty()) {
                logger.warn("Environment variable {} is not set - credential will be blank", envVar);
                return "";
            }
            return envValue;
        }
        return rawValue;
    }
}
