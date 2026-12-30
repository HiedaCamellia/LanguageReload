package org.hiedacamellia.languagereload.core.event;

import net.minecraftforge.eventbus.api.Event;
import org.hiedacamellia.languagereload.core.search.LanguageProfile;
import org.hiedacamellia.languagereload.core.search.TranslationSnapshot;

public final class LanguageSearchIndexInvalidatedEvent extends Event {
    private final LanguageProfile profile;
    private final TranslationSnapshot snapshot;

    public LanguageSearchIndexInvalidatedEvent(LanguageProfile profile, TranslationSnapshot snapshot) {
        this.profile = profile;
        this.snapshot = snapshot;
    }

    public LanguageProfile profile() { return profile; }
    public TranslationSnapshot snapshot() { return snapshot; }
}
