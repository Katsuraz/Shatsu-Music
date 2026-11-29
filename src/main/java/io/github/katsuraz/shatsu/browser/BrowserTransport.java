package io.github.katsuraz.shatsu.browser;

import java.util.concurrent.CompletionStage;
import com.google.gson.JsonElement;

/** Asynchronous, single-browser transport. No credentials or page contents are logged. */
public interface BrowserTransport extends AutoCloseable {
    CompletionStage<Void> open(String url);
    default boolean canNavigate(){return false;}
    default CompletionStage<Void> navigate(String url){return java.util.concurrent.CompletableFuture.failedFuture(new UnsupportedOperationException("navigation unavailable"));}
    CompletionStage<JsonElement> evaluate(String trustedScript);
    default CompletionStage<JsonElement> evaluate(String trustedScript,boolean userGesture){return evaluate(trustedScript);}
    /** Independent, read-back audio control channel; no filter recovery or metadata polling. */
    default CompletionStage<JsonElement> evaluateAudio(String trustedScript){return evaluate(trustedScript);}
    @Override void close();
}
