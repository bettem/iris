package com.github.bettem.iris.domain.model;

import com.github.bettem.iris.domain.exception.TooManyFilesException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static com.github.bettem.iris.support.PasteFixtures.aPublicPaste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Paste")
class PasteTest {

    @Test
    @DisplayName("orders its files by sequence")
    void ordersFiles() {
        var paste = aPublicPaste().files(
                new PasteFile(5, null, null, "c"),
                new PasteFile(0, null, null, "a"),
                new PasteFile(2, null, null, "b")).build();

        assertThat(paste.getFiles()).extracting(PasteFile::content).containsExactly("a", "b", "c");
    }

    @Test
    @DisplayName("finds a file by sequence")
    void findsFile() {
        var paste = aPublicPaste().files(new PasteFile(1, "x", null, "one"), new PasteFile(4, null, null, "four")).build();

        assertThat(paste.findFile(4)).map(PasteFile::content).contains("four");
        assertThat(paste.findFile(2)).isEmpty();
    }

    @Test
    @DisplayName("needs at least one file")
    void needsAFile() {
        assertThatThrownBy(() -> aPublicPaste().files().build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("holds up to 20 files")
    void allowsTwentyFiles() {
        assertThat(aPublicPaste().files(files(Paste.MAX_FILES)).build().getFiles()).hasSize(20);
    }

    @Test
    @DisplayName("rejects more than 20 files with TooManyFilesException")
    void rejectsTooManyFiles() {
        assertThatThrownBy(() -> aPublicPaste().files(files(21)).build())
                .isInstanceOf(TooManyFilesException.class)
                .hasMessage("A paste can have at most 20 files, got 21");
    }

    static PasteFile[] files(int count) {
        return IntStream.range(0, count).mapToObj(i -> new PasteFile(i, null, null, "file " + i)).toArray(PasteFile[]::new);
    }

    @Test
    @DisplayName("rejects two files with the same sequence")
    void rejectsDuplicateSequence() {
        assertThatThrownBy(() -> aPublicPaste().files(new PasteFile(1, null, null, "a"), new PasteFile(1, null, null, "b")).build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1");
    }

    @Test
    @DisplayName("a file needs content and a non-negative sequence; title and language are optional")
    void fileInvariants() {
        assertThatThrownBy(() -> new PasteFile(-1, null, null, "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PasteFile(0, null, null, null)).isInstanceOf(NullPointerException.class);
        assertThat(new PasteFile(0, null, null, "").content()).isEmpty();
    }
}
