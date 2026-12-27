package bridge;

public class AcctStateService {

    @CobolBacked("ACCTSTATE")
    public void acctState(
            @Binary int actionCode,
            @Context(bytes = 64) CobolContext ctxData) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
