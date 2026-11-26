# Experimental browser adapter

Verified public upstream interfaces:
- [MCEF Modern API](https://github.com/DimasKama/mcef-modern/blob/master/src/main/java/net/dimaskama/mcef/api/MCEFApi.java): asynchronous getInstanceFuture, createBrowser.
- [MCEF browser API](https://github.com/DimasKama/mcef-modern/blob/master/src/main/java/net/dimaskama/mcef/api/MCEFBrowser.java): resize, close, underlying CefBrowser.
- [JCEF DevTools client d3de827](https://github.com/chromiumembedded/java-cef/blob/d3de827/java/org/cef/browser/CefDevToolsClient.java): executeDevToolsMethod returns a CompletableFuture of JSON method result.

This checkpoint uses an independent CDP Runtime.evaluate path rather than registering a shared native router prematurely. Scripts are fixed, top-frame and exact-origin restricted; the native client executor owns browser creation/operations. A bounded worker polls only while provider is active; repeated evaluation failures stop polling. No API keys or authentication tokens handled.

Important limitations: no client UI/command wiring, no runtime verification, no queue/history implementation, no login interface or filtering. Media Session and DOM selectors must be validated against the actual website. Initial navigation uses MCEF's global request context; persistent login is not verified. MCEF's upstream implementation sets disable-web-security; this is a security concern to resolve before enabling account sign-in. No arbitrary URL or script exposure. Observations after dispatch are heuristic confirmation, not guaranteed causal attribution. Same-song repeat/previous restart not yet supported. Spotify deferred until legitimate API/DRM feasibility review.
