package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.fail;

import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;

public class SoundFontManagerValidationTest {
    @Test public void acceptsCompleteRiffSfbkContainerHeader() throws Exception {
        File file = writeHeader(new byte[] {
                'R', 'I', 'F', 'F', 4, 0, 0, 0, 's', 'f', 'b', 'k'
        });
        try {
            SoundFontManager.validateSf2Header(file);
        } finally {
            file.delete();
        }
    }

    @Test public void rejectsNonRiffContainer() throws Exception {
        File file = writeHeader(new byte[] {
                'N', 'O', 'P', 'E', 4, 0, 0, 0, 's', 'f', 'b', 'k'
        });
        try {
            expectInvalid(file);
        } finally {
            file.delete();
        }
    }

    @Test public void rejectsNonSoundFontRiffForm() throws Exception {
        File file = writeHeader(new byte[] {
                'R', 'I', 'F', 'F', 4, 0, 0, 0, 'W', 'A', 'V', 'E'
        });
        try {
            expectInvalid(file);
        } finally {
            file.delete();
        }
    }

    @Test public void rejectsTruncatedRiffPayload() throws Exception {
        File file = writeHeader(new byte[] {
                'R', 'I', 'F', 'F', 32, 0, 0, 0, 's', 'f', 'b', 'k'
        });
        try {
            expectInvalid(file);
        } finally {
            file.delete();
        }
    }

    @Test public void rejectsFilesShorterThanRiffHeader() throws Exception {
        File file = writeHeader(new byte[] {'R', 'I', 'F', 'F', 4, 0, 0, 0});
        try {
            expectInvalid(file);
        } finally {
            file.delete();
        }
    }

    private static File writeHeader(byte[] header) throws Exception {
        File file = File.createTempFile("fluidsynth-sf2-header-", ".tmp");
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(header);
        }
        return file;
    }

    private static void expectInvalid(File file) throws Exception {
        try {
            SoundFontManager.validateSf2Header(file);
            fail("O cabeçalho inválido deveria ser rejeitado.");
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
    }
}
