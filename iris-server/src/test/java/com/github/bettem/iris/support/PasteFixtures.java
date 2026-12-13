package com.github.bettem.iris.support;

import com.github.bettem.iris.domain.id.PasteId;
import com.github.bettem.iris.domain.id.PasteName;
import com.github.bettem.iris.domain.model.Paste;
import com.github.bettem.iris.domain.model.PasteFile;
import com.github.bettem.iris.domain.type.PasteVisibility;
import com.github.bettem.iris.domain.util.PasswordHash;
import com.github.bettem.iris.domain.util.PasswordHasher;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Shared test data: a fluent builder for {@link Paste} and a known password.
 */
public final class PasteFixtures {

    /**
     * Reference time for fixtures. The use cases read the real clock, so this is "now" at class load,
     * truncated to millis because the database stores epoch millis. Expiry offsets in tests are kept
     * well clear of the test's runtime.
     */
    public static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    public static final String PASSWORD = "correct horse battery staple";

    private static PasswordHasher hasher;
    private static PasswordHash passwordHash;

    private PasteFixtures() {
    }

    /** Real hasher, created once (BCrypt cost 12 is slow). */
    public static synchronized PasswordHasher hasher() {
        if (hasher == null) {
            hasher = new PasswordHasher();
        }
        return hasher;
    }

    /** Hash of {@link #PASSWORD}, computed once. */
    public static synchronized PasswordHash passwordHash() {
        if (passwordHash == null) {
            passwordHash = hasher().hash(PASSWORD);
        }
        return passwordHash;
    }

    public static Builder aPaste() {
        return new Builder();
    }

    public static Builder aPublicPaste() {
        return aPaste().visibility(PasteVisibility.PUBLIC);
    }

    public static Builder anUnlistedPaste() {
        return aPaste().visibility(PasteVisibility.UNLISTED);
    }

    /** A private paste protected by {@link #PASSWORD}. */
    public static Builder aPrivatePaste() {
        return aPaste().visibility(PasteVisibility.PRIVATE).passwordHash(passwordHash());
    }

    public static final class Builder {
        private PasteId id = PasteId.generate();
        private PasteName name = PasteName.generate();
        private String title = "Hello";
        private String content = "System.out.println(\"hello\");";
        private String language = "java";
        private List<PasteFile> files;
        private PasteVisibility visibility = PasteVisibility.PUBLIC;
        private PasswordHash passwordHash;
        private Instant createdAt = NOW.minus(Duration.ofHours(1));
        private Instant updatedAt = NOW.minus(Duration.ofHours(1));
        private Instant expiresAt;

        public Builder id(PasteId id) { this.id = id; return this; }
        public Builder name(String name) { this.name = new PasteName(name); return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder language(String language) { this.language = language; return this; }
        public Builder files(PasteFile... files) { this.files = List.of(files); return this; }
        public Builder visibility(PasteVisibility visibility) { this.visibility = visibility; return this; }
        public Builder passwordHash(PasswordHash passwordHash) { this.passwordHash = passwordHash; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }

        public Builder expiresIn(Duration duration) { return expiresAt(NOW.plus(duration)); }
        public Builder expiredFor(Duration duration) { return expiresAt(NOW.minus(duration)); }

        public Paste build() {
            var pasteFiles = files != null ? files : List.of(new PasteFile(0, null, language, content));
            return new Paste(id, name, title, pasteFiles, visibility, passwordHash, createdAt, updatedAt, expiresAt);
        }
    }
}
