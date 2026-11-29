package io.github.katsuraz.shatsu.browser;

import java.util.concurrent.CompletionStage;
import com.google.gson.JsonElement;

/** Asynchronous, single-browser transport. No credentials or page contents are logged. */
public interface BrowserTransport extends AutoCloseable {
    CompletionStage<Void> open(String url);
    CompletionStage<JsonElement> evaluate(String trustedScript);
    default CompletionStage<JsonElement> evaluate(String trustedScript,boolean userGesture){return evaluate(trustedScript);}
    @Override void close();
}
