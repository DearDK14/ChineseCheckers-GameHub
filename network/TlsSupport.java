package network;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * TLS/SSL socket provisioning for GameHub TCP connections.
 * Auto-provisions a local PKCS12 keystore on the server using JDK keytool
 * and pins server certificate fingerprints on clients (Trust-On-First-Use).
 */
public final class TlsSupport {

    private static final String KEY_ALIAS = "gamehub";
    private static final char[] KEYSTORE_PASSWORD = "GameHubTlsStore#2026".toCharArray();
    private static final Map<String, String> KNOWN_HOST_FINGERPRINTS = new ConcurrentHashMap<>();

    private TlsSupport() {}

    public static boolean isTlsEnabledByDefault() {
        return !"false".equalsIgnoreCase(System.getProperty("gamehub.tls", "true"));
    }

    public static SSLServerSocket createServerSocket(int port, Path keystorePath) throws IOException {
        try {
            ensureServerKeystore(keystorePath);
            KeyStore ks = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(keystorePath)) {
                ks.load(in, KEYSTORE_PASSWORD);
            }

            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, KEYSTORE_PASSWORD);

            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(kmf.getKeyManagers(), null, new SecureRandom());

            SSLServerSocket serverSocket = (SSLServerSocket) ctx.getServerSocketFactory().createServerSocket(port);
            restrictToModernTls(serverSocket.getSupportedProtocols(), serverSocket::setEnabledProtocols);
            return serverSocket;
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Failed to initialize TLS server socket: " + e.getMessage(), e);
        }
    }

    public static SSLSocket createClientSocket(String host, int port) throws IOException {
        try {
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, new TrustManager[] { createTofuTrustManager(host, port) }, new SecureRandom());
            SSLSocket socket = (SSLSocket) ctx.getSocketFactory().createSocket(host, port);
            restrictToModernTls(socket.getSupportedProtocols(), socket::setEnabledProtocols);
            socket.startHandshake();
            return socket;
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Failed to establish TLS connection: " + e.getMessage(), e);
        }
    }

    private static void ensureServerKeystore(Path keystorePath) throws IOException, InterruptedException {
        if (Files.exists(keystorePath)) {
            return;
        }
        Path parent = keystorePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        String keytoolBin = resolveKeytoolBinary();
        List<String> cmd = Arrays.asList(
                keytoolBin,
                "-genkeypair",
                "-alias", KEY_ALIAS,
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-sigalg", "SHA256withRSA",
                "-validity", "3650",
                "-keystore", keystorePath.toAbsolutePath().toString(),
                "-storetype", "PKCS12",
                "-storepass", new String(KEYSTORE_PASSWORD),
                "-keypass", new String(KEYSTORE_PASSWORD),
                "-dname", "CN=GameHubServer, OU=NetworksLab, O=ChineseCheckers, C=IN",
                "-noprompt"
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        boolean finished = process.waitFor(20, TimeUnit.SECONDS);
        if (!finished || process.exitValue() != 0 || !Files.exists(keystorePath)) {
            throw new IOException("Could not generate TLS keystore via keytool: " + output.trim());
        }
    }

    private static String resolveKeytoolBinary() {
        String javaHome = System.getProperty("java.home");
        if (javaHome != null && !javaHome.isBlank()) {
            Path candidate = Path.of(javaHome, "bin", isWindows() ? "keytool.exe" : "keytool");
            if (Files.isExecutable(candidate)) {
                return candidate.toString();
            }
        }
        return "keytool";
    }

    private static boolean isWindows() {
        String os = System.getProperty("os.name", "");
        return os.toLowerCase().contains("win");
    }

    private static void restrictToModernTls(String[] supported, java.util.function.Consumer<String[]> setter) {
        if (supported == null) {
            return;
        }
        List<String> allowed = new ArrayList<>();
        for (String p : supported) {
            if ("TLSv1.3".equals(p) || "TLSv1.2".equals(p)) {
                allowed.add(p);
            }
        }
        if (!allowed.isEmpty()) {
            setter.accept(allowed.toArray(new String[0]));
        }
    }

    private static TrustManager createTofuTrustManager(String host, int port) {
        loadKnownHostsOnce();
        String endpointKey = (host == null ? "localhost" : host.trim().toLowerCase()) + ":" + port;
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {}

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                if (chain == null || chain.length == 0) {
                    throw new CertificateException("Empty server certificate chain");
                }
                String fingerprint = sha256Fingerprint(chain[0]);
                String existing = KNOWN_HOST_FINGERPRINTS.putIfAbsent(endpointKey, fingerprint);
                if (existing != null && !existing.equals(fingerprint)) {
                    String h = host == null ? "" : host.trim().toLowerCase();
                    boolean isDynamicEndpoint = "127.0.0.1".equals(h)
                            || "localhost".equals(h)
                            || h.endsWith(".proxy.rlwy.net")
                            || h.endsWith(".fly.dev");
                    if (!isDynamicEndpoint) {
                        throw new CertificateException("TLS certificate fingerprint mismatch for " + endpointKey);
                    }
                    KNOWN_HOST_FINGERPRINTS.put(endpointKey, fingerprint);
                }
                persistKnownHosts();
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
    }

    private static String sha256Fingerprint(X509Certificate cert) throws CertificateEncodingException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(cert.getEncoded());
            return Base64.getEncoder().encodeToString(digest);
        } catch (CertificateEncodingException e) {
            throw e;
        } catch (Exception e) {
            throw new CertificateEncodingException("Unable to fingerprint certificate", e);
        }
    }

    private static volatile boolean knownHostsLoaded = false;

    private static synchronized void loadKnownHostsOnce() {
        if (knownHostsLoaded) {
            return;
        }
        knownHostsLoaded = true;
        try {
            Path knownHosts = getKnownHostsPath();
            if (Files.exists(knownHosts)) {
                for (String line : Files.readAllLines(knownHosts, StandardCharsets.UTF_8)) {
                    String[] parts = line.split("=", 2);
                    if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                        KNOWN_HOST_FINGERPRINTS.put(parts[0].trim(), parts[1].trim());
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private static synchronized void persistKnownHosts() {
        try {
            Path knownHosts = getKnownHostsPath();
            Path parent = knownHosts.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : KNOWN_HOST_FINGERPRINTS.entrySet()) {
                sb.append(e.getKey()).append("=").append(e.getValue()).append(System.lineSeparator());
            }
            Files.writeString(knownHosts, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    private static Path getKnownHostsPath() {
        String home = System.getProperty("user.home", ".");
        return Path.of(home, ".chinesecheckers", "known_hosts.db");
    }

    public static void clearKnownHost(String host, int port) {
        String endpointKey = (host == null ? "localhost" : host.trim().toLowerCase()) + ":" + port;
        KNOWN_HOST_FINGERPRINTS.remove(endpointKey);
    }

    public static void forgetAllKnownHosts() {
        KNOWN_HOST_FINGERPRINTS.clear();
    }

    public static File defaultKeystoreFile() {
        return Path.of("data", "server-keystore.p12").toFile();
    }
}
