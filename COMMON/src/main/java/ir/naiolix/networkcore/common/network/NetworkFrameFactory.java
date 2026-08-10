package ir.naiolix.networkcore.common.network;

final class NetworkFrameFactory {

    private final RedisBusSettings settings;
    private final NetworkFrameCodec codec;
    private final NetworkSignatureService signatures;

    NetworkFrameFactory(RedisBusSettings settings) {
        this.settings = settings;
        this.codec = new NetworkFrameCodec();
        this.signatures = new NetworkSignatureService(settings.securitySecret());
    }

    String encode(PendingPublish pending) {
        NetworkFrame unsigned = create(pending, "");
        String signature = this.signatures.sign(unsigned);
        NetworkFrame signed = create(pending, signature);

        return this.codec.encode(signed);
    }

    NetworkFrame decode(String rawMessage) {
        return this.codec.decode(rawMessage);
    }

    boolean verify(NetworkFrame frame) {
        return this.signatures.verify(frame);
    }

    private NetworkFrame create(PendingPublish pending, String signature) {
        return new NetworkFrame(
            pending.id(),
            this.settings.protocolVersion(),
            pending.channel(),
            pending.type(),
            this.settings.localIdentity().nodeId(),
            pending.targetNode(),
            pending.createdAtEpochMilli(),
            pending.payload(),
            signature
        );
    }
}
