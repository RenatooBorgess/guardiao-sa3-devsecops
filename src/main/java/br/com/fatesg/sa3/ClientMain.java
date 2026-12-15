package br.com.fatesg.sa3;

import br.com.fatesg.sa3.proto.*;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;
import io.grpc.netty.shaded.io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import java.io.File;
import java.util.concurrent.TimeUnit;

public final class ClientMain {
    private static final Metadata.Key<String> AUTH =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);
    public static void main(String[] args) throws Exception {
        String token = System.getenv("JWT_TOKEN");
        if (token == null || token.isBlank()) {
            String user = ServerMain.env("CLIENT_USER", "renato");
            Role role = Role.fromClaim(ServerMain.env("CLIENT_ROLE", "SRE"));
            token = new JwtService(ServerMain.env("JWT_SECRET", "dev-only-change-this-secret-at-least-32-bytes"))
                    .issue(user, role, 3600);
            System.out.println("JWT de demonstração gerado localmente (não usar em produção).");
        }
        Metadata headers = new Metadata(); headers.put(AUTH, "Bearer " + token);
        ManagedChannel channel = NettyChannelBuilder.forAddress(
                ServerMain.env("GRPC_HOST", "localhost"),
                Integer.parseInt(ServerMain.env("GRPC_PORT", "8443")))
                .sslContext(GrpcSslContexts.forClient().trustManager(new File(ServerMain.env("TLS_CA", "certs/ca.crt"))).build())
                .intercept(MetadataUtils.newAttachHeadersInterceptor(headers)).build();
        try {
            CloudOperationsGrpc.CloudOperationsBlockingStub stub = CloudOperationsGrpc.newBlockingStub(channel);
            OperationRequest request = OperationRequest.newBuilder().setTargetNode("cluster-node-01")
                    .setEnvironment("staging").setDescription("Deploy demonstrativo").build();
            OperationResponse response = stub.deploy(request);
            System.out.println("accepted=" + response.getAccepted() + " id=" + response.getOperationId());
            System.out.println(response.getMessage());
        } finally {
            channel.shutdown(); channel.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}