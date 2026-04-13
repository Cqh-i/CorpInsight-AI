package com.corpinsight.infra;

import java.util.ArrayList;
import java.util.List;

public final class OutboundContext {

    private static final ThreadLocal<List<String>> URLS = ThreadLocal.withInitial(ArrayList::new);

    private OutboundContext() {
    }

    public static void addUrl(String url) {
        URLS.get().add(url);
    }

    public static List<String> drainUrls() {
        List<String> urls = URLS.get();
        List<String> copy = List.copyOf(urls);
        urls.clear();
        return copy;
    }
}
