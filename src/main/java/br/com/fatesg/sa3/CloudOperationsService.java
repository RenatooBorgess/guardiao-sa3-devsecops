package br.com.fatesg.sa3;

import br.com.fatesg.sa3.proto.*;
import io.grpc.stub.StreamObserver;
import java.util.UUID;

public final class CloudOperationsService extends CloudOperationsGrpc.CloudOperationsImplBase {
    private final AuditLogger audit;
    public CloudOperationsService(AuditLogger audit) { this.audit = audit; }
    @Override public void deploy(OperationRequest request, StreamObserver<OperationResponse> observer) {
        execute("Deploy", request, observer);
    }
    @Override public void restart(OperationRequest request, StreamObserver<OperationResponse> observer) {
        execute("Restart", request, observer);
    }
    @Override public void readLogs(OperationRequest request, StreamObserver<OperationResponse> observer) {
        execute("ReadLogs", request, observer);
    }
    private void execute(String action, OperationRequest request, StreamObserver<OperationResponse> observer) {
        JwtService.Identity identity = Sa3ServerInterceptor.IDENTITY.get();
        String id = UUID.randomUUID().toString();
        String msg = action + " solicitado para nó=" + request.getTargetNode()
                + ", ambiente=" + request.getEnvironment() + ", operador=" + identity.username()
                + ". Execução simulada pelo protótipo.";
        audit.record(identity.username(), identity.role().name(), action, "EXECUTED",
                "operation_id=" + id + "; response=accepted=true; " + msg, "service-node");
        observer.onNext(OperationResponse.newBuilder().setAccepted(true).setMessage(msg).setOperationId(id).build());
        observer.onCompleted();
    }
}