package br.com.fatesg.sa3;

import io.grpc.*;
import java.net.SocketAddress;
import java.util.Map;
import java.util.Set;

public final class Sa3ServerInterceptor implements ServerInterceptor {
    public static final Context.Key<JwtService.Identity> IDENTITY = Context.key("sa3-identity");
    private static final Metadata.Key<String> AUTHORIZATION =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);
    private final JwtService jwt;
    private final AuditLogger audit;
    private final Map<Role, Set<String>> permissions = Map.of(
            Role.DEVELOPER, Set.of("Deploy", "ReadLogs"),
            Role.SRE, Set.of("Deploy", "Restart", "ReadLogs"),
            Role.ADMIN, Set.of("Deploy", "Restart", "ReadLogs")
    );
    public Sa3ServerInterceptor(JwtService jwt, AuditLogger audit) {
        this.jwt = jwt; this.audit = audit;
    }
    @Override public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
        String method = call.getMethodDescriptor().getBareMethodName();
        String source = remote(call.getAttributes().get(Grpc.TRANSPORT_ATTR_REMOTE_ADDR));
        String raw = headers.get(AUTHORIZATION);
        JwtService.Identity identity = null;
        try {
            if (raw == null || !raw.startsWith("Bearer "))
                throw new SecurityException("Metadado authorization Bearer ausente");
            identity = jwt.validate(raw.substring(7).trim());
        } catch (Exception ex) {
            audit.record("ANONYMOUS", "UNKNOWN", method, "DENIED", ex.getMessage(), source);
            call.close(Status.UNAUTHENTICATED.withDescription("Token JWT inválido ou ausente"), new Metadata());
            return new ServerCall.Listener<>() {};
        }
        if (!permissions.getOrDefault(identity.role(), Set.of()).contains(method)) {
            audit.record(identity.username(), identity.role().name(), method, "DENIED",
                    "Permissão RBAC insuficiente", source);
            call.close(Status.PERMISSION_DENIED.withDescription("Papel sem permissão para a operação"), new Metadata());
            return new ServerCall.Listener<>() {};
        }
        audit.record(identity.username(), identity.role().name(), method, "AUTHORIZED",
                "Chamada autorizada; execução encaminhada ao serviço", source);
        Context context = Context.current().withValue(IDENTITY, identity);
        return Contexts.interceptCall(context, call, headers, next);
    }
    private static String remote(SocketAddress address) { return address == null ? "unknown" : address.toString(); }
}