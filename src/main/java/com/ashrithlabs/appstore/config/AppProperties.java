package com.ashrithlabs.appstore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Platform platform = new Platform();
    private Cors cors = new Cors();
    private Pagination pagination = new Pagination();
    private Security security = new Security();
    private Admin admin = new Admin();
    private Github github = new Github();
    private Webhooks webhooks = new Webhooks();
    private RateLimit rateLimit = new RateLimit();

    public Platform getPlatform() { return platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Pagination getPagination() { return pagination; }
    public void setPagination(Pagination pagination) { this.pagination = pagination; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin admin) { this.admin = admin; }
    public Github getGithub() { return github; }
    public void setGithub(Github github) { this.github = github; }
    public Webhooks getWebhooks() { return webhooks; }
    public void setWebhooks(Webhooks webhooks) { this.webhooks = webhooks; }
    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

    public static class Platform {
        private String name = "Ashrith Labs";
        private String description = "Personal Application Distribution Platform";
        private String baseUrl = "http://localhost:8080";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:3000", "http://localhost:5173");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Pagination {
        private int defaultPageSize = 20;
        private int maxPageSize = 100;

        public int getDefaultPageSize() { return defaultPageSize; }
        public void setDefaultPageSize(int defaultPageSize) { this.defaultPageSize = defaultPageSize; }
        public int getMaxPageSize() { return maxPageSize; }
        public void setMaxPageSize(int maxPageSize) { this.maxPageSize = maxPageSize; }
    }

    public static class Security {
        private Jwt jwt = new Jwt();
        private UrlValidation urlValidation = new UrlValidation();

        public Jwt getJwt() { return jwt; }
        public void setJwt(Jwt jwt) { this.jwt = jwt; }
        public UrlValidation getUrlValidation() { return urlValidation; }
        public void setUrlValidation(UrlValidation urlValidation) { this.urlValidation = urlValidation; }

        public static class Jwt {
            private String secret = "";
            private String issuer = "ashrith-labs-app-store";
            private long accessExpirationSeconds = 900;
            private long refreshExpirationSeconds = 604800;

            public String getSecret() { return secret; }
            public void setSecret(String secret) { this.secret = secret; }
            public String getIssuer() { return issuer; }
            public void setIssuer(String issuer) { this.issuer = issuer; }
            public long getAccessExpirationSeconds() { return accessExpirationSeconds; }
            public void setAccessExpirationSeconds(long accessExpirationSeconds) { this.accessExpirationSeconds = accessExpirationSeconds; }
            public long getRefreshExpirationSeconds() { return refreshExpirationSeconds; }
            public void setRefreshExpirationSeconds(long refreshExpirationSeconds) { this.refreshExpirationSeconds = refreshExpirationSeconds; }
        }

        public static class UrlValidation {
            private boolean allowHttp = false;
            private boolean resolveDns = true;

            public boolean isAllowHttp() { return allowHttp; }
            public void setAllowHttp(boolean allowHttp) { this.allowHttp = allowHttp; }
            public boolean isResolveDns() { return resolveDns; }
            public void setResolveDns(boolean resolveDns) { this.resolveDns = resolveDns; }
        }
    }

    public static class Admin {
        private boolean seedEnabled = true;
        private String email = "";
        private String password = "";
        private String displayName = "Ashrith Admin";

        public boolean isSeedEnabled() { return seedEnabled; }
        public void setSeedEnabled(boolean seedEnabled) { this.seedEnabled = seedEnabled; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
    }

    public static class Github {
        private String apiBaseUrl = "https://api.github.com";
        private String token = "";
        private String webhookSecret = "";
        private boolean syncEnabled = false;
        private String syncCron = "0 */30 * * * *";
        private int connectTimeoutMs = 5000;
        private int readTimeoutMs = 10000;
        private int maxRetries = 2;

        public String getApiBaseUrl() { return apiBaseUrl; }
        public void setApiBaseUrl(String apiBaseUrl) { this.apiBaseUrl = apiBaseUrl; }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getWebhookSecret() { return webhookSecret; }
        public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
        public boolean isSyncEnabled() { return syncEnabled; }
        public void setSyncEnabled(boolean syncEnabled) { this.syncEnabled = syncEnabled; }
        public String getSyncCron() { return syncCron; }
        public void setSyncCron(String syncCron) { this.syncCron = syncCron; }
        public int getConnectTimeoutMs() { return connectTimeoutMs; }
        public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
        public int getReadTimeoutMs() { return readTimeoutMs; }
        public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    }

    public static class Webhooks {
        private String vercelSecret = "";
        private String renderSecret = "";
        private String netlifySecret = "";
        private String customSecret = "";

        public String getVercelSecret() { return vercelSecret; }
        public void setVercelSecret(String vercelSecret) { this.vercelSecret = vercelSecret; }
        public String getRenderSecret() { return renderSecret; }
        public void setRenderSecret(String renderSecret) { this.renderSecret = renderSecret; }
        public String getNetlifySecret() { return netlifySecret; }
        public void setNetlifySecret(String netlifySecret) { this.netlifySecret = netlifySecret; }
        public String getCustomSecret() { return customSecret; }
        public void setCustomSecret(String customSecret) { this.customSecret = customSecret; }
    }

    public static class RateLimit {
        private boolean enabled = true;
        private int loginMaxRequests = 10;
        private int loginWindowSeconds = 60;
        private int downloadMaxRequests = 30;
        private int downloadWindowSeconds = 60;
        private int webhookMaxRequests = 60;
        private int webhookWindowSeconds = 60;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getLoginMaxRequests() { return loginMaxRequests; }
        public void setLoginMaxRequests(int loginMaxRequests) { this.loginMaxRequests = loginMaxRequests; }
        public int getLoginWindowSeconds() { return loginWindowSeconds; }
        public void setLoginWindowSeconds(int loginWindowSeconds) { this.loginWindowSeconds = loginWindowSeconds; }
        public int getDownloadMaxRequests() { return downloadMaxRequests; }
        public void setDownloadMaxRequests(int downloadMaxRequests) { this.downloadMaxRequests = downloadMaxRequests; }
        public int getDownloadWindowSeconds() { return downloadWindowSeconds; }
        public void setDownloadWindowSeconds(int downloadWindowSeconds) { this.downloadWindowSeconds = downloadWindowSeconds; }
        public int getWebhookMaxRequests() { return webhookMaxRequests; }
        public void setWebhookMaxRequests(int webhookMaxRequests) { this.webhookMaxRequests = webhookMaxRequests; }
        public int getWebhookWindowSeconds() { return webhookWindowSeconds; }
        public void setWebhookWindowSeconds(int webhookWindowSeconds) { this.webhookWindowSeconds = webhookWindowSeconds; }
    }
}
