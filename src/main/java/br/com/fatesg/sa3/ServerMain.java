package br.com.fatesg.sa3;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import java.io.File;
import java.util.concurrent.TimeUnit;

public final class ServerMain {
    public static void main(String[] args) throws Exception {
        String secret = env("JWT_SECRET", "dev-only-change-this-secret-at-least-32-bytes");
        String cert = env("TLS_CERT", "certs/server.crt");
        String key = env("TLS_KEY", "certs/server.key");
        String auditFile = env("AUDIT_FILE", "data/audit.jsonl");
        int port = Integer.parseInt(env("GRPC_PORT", "8443"));
        AuditLogger audit = new AuditLogger(auditFile);
        Server server = NettyServerBuilder.forPort(port)
                .sslContext(GrpcSslContexts.forServer(new File(cert), new File(key)).build())
                .addService(new CloudOperationsService(audit))
                .intercept(new Sa3ServerInterceptor(new JwtService(secret), audit))
                .build().start();
        System.out.println("Servidor SA3 gRPC/TLS iniciado na porta " + port);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
            try { if (!server.awaitTermination(5, TimeUnit.SECONDS)) server.shutdownNow(); }
            catch (InterruptedException e) { server.shutdownNow(); Thread.currentThread().interrupt(); }
        }));
        server.awaitTermination();
    }
    static String env(String name, String fallback) {
        String value = System.getenv(name); return value == null || value.isBlank() ? fallback : value;
    }
}