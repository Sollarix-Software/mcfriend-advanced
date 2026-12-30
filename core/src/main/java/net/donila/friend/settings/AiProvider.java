package net.donila.friend.settings;

/** OpenAI-compatible providers. The request still uses the url stored in mcfriend.json. */
public enum AiProvider {
    OLLAMA("http://127.0.0.1:11434/v1/chat/completions", false),
    OPENAI("https://api.openai.com/v1/chat/completions", true),
    OPENROUTER("https://openrouter.ai/api/v1/chat/completions", true),
    LMSTUDIO("http://127.0.0.1:1234/v1/chat/completions", false),
    COMPATIBLE(OLLAMA.suggestedUrl(), false);

    private final String url;
    private final boolean fixed;

    AiProvider(String url, boolean fixed) {
        this.url = url;
        this.fixed = fixed;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String fixedUrl() {
        return fixed ? url : null;
    }

    public String suggestedUrl() {
        return url;
    }

    public String selectedUrl(AiProvider previous, String current) {
        String fixed = fixedUrl();
        if (fixed != null) return fixed;
        if (current == null || current.codePoints().allMatch(Character::isWhitespace) || previous != null && previous.fixedUrl() != null) {
            return suggestedUrl();
        }
        // Адрес из стандартного шаблона следует за провайдером, введённый вручную остаётся.
        if (previous != this && (OLLAMA.suggestedUrl().equals(current) || LMSTUDIO.suggestedUrl().equals(current))) {
            return suggestedUrl();
        }
        return current;
    }

    public boolean editsUrl() {
        return fixedUrl() == null;
    }

    public boolean usesKey() {
        return fixed || this == COMPATIBLE;
    }

    public boolean requiresKey() {
        return fixed;
    }

    public static AiProvider fromId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (AiProvider provider : values()) {
            if (provider.id().equals(id)) return provider;
        }
        return null;
    }
}
