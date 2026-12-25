package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class MidiPartRouterTest {
    private static final class Event {
        final int status, data1, data2;
        Event(int status, int data1, int data2) {
            this.status = status; this.data1 = data1; this.data2 = data2;
        }
    }

    private static final class Harness implements MidiPartRouter.SnapshotProvider,
            MidiPartRouter.EventSink, MidiPartRouter.EngineChannelResolver {
        final List<InstrumentPart> parts = new ArrayList<>();
        final List<MidiInputRoute> routes = new ArrayList<>();
        final List<Event> events = new ArrayList<>();
        final java.util.Map<String, Integer> channels = new java.util.HashMap<>();

        @Override public List<InstrumentPart> getParts() { return parts; }
        @Override public List<MidiInputRoute> getRoutes() { return routes; }
        @Override public boolean send(int status, int data1, int data2) {
            events.add(new Event(status, data1, data2)); return true;
        }
        @Override public int resolve(InstrumentPart part) {
            Integer channel = channels.get(part.getId()); return channel == null ? -1 : channel;
        }
        void addPart(String id, int destinationChannel, boolean programChange, List<Integer> controllers) {
            parts.add(new InstrumentPart(id, id, "/soundfonts/" + id + ".sf2", id + ".sf2",
                    0, 0, true, Collections.singletonList(0), programChange, controllers));
            channels.put(id, destinationChannel);
        }
        MidiPartRouter createRouter() { return new MidiPartRouter(this, this, this); }
        int count(int command) {
            int count = 0;
            for (Event event : events) if ((event.status & 0xF0) == command) count++;
            return count;
        }
        boolean has(int status, int data1, int data2) {
            for (Event event : events)
                if (event.status == status && event.data1 == data1 && event.data2 == data2) return true;
            return false;
        }
    }

    @Test public void oneInputFansOutToEveryConfiguredInstrument() {
        Harness h = new Harness();
        h.addPart("piano", 2, false, Collections.singletonList(64));
        h.addPart("strings", 5, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Arrays.asList("piano", "strings")));
        MidiPartRouter router = h.createRouter();
        router.send(this, 0x90, 60, 100);
        router.send(this, 0x80, 60, 0);
        assertTrue(h.has(0x92, 60, 100));
        assertTrue(h.has(0x95, 60, 100));
        assertTrue(h.has(0x82, 60, 0));
        assertTrue(h.has(0x85, 60, 0));
        assertEquals(2, h.count(0x90));
        assertEquals(2, h.count(0x80));
    }

    @Test public void oneInstrumentReceivesNotesFromMultipleInputChannels() {
        Harness h = new Harness();
        h.addPart("piano", 3, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        h.routes.add(new MidiInputRoute(1, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();

        router.send(this, 0x90, 60, 90);
        router.send(this, 0x91, 67, 95);
        router.send(this, 0x80, 60, 0);
        router.send(this, 0x81, 67, 0);

        assertTrue(h.has(0x93, 60, 90));
        assertTrue(h.has(0x93, 67, 95));
        assertTrue(h.has(0x83, 60, 0));
        assertTrue(h.has(0x83, 67, 0));
    }

    @Test public void overlappingSourcesDoNotReleaseEachOthersHeldNote() {
        Harness h = new Harness();
        h.addPart("piano", 3, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();
        router.send(sourceA, 0x90, 64, 90);
        router.send(sourceB, 0x90, 64, 95);
        router.send(sourceA, 0x80, 64, 0);
        assertEquals("A note-off must wait while B still owns the same note", 0, h.count(0x80));
        router.send(sourceB, 0x80, 64, 0);
        assertEquals(2, h.count(0x80));
    }

    @Test public void sustainIsReleasedOnlyAfterItsLastSourceOwnerReleases() {
        Harness h = new Harness();
        h.addPart("piano", 4, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();
        router.send(sourceA, 0xB0, 64, 127);
        router.send(sourceB, 0xB0, 64, 127);
        router.send(sourceA, 0xB0, 64, 0);
        assertFalse(h.has(0xB4, 64, 0));
        router.send(sourceB, 0xB0, 64, 0);
        assertTrue(h.has(0xB4, 64, 0));
    }

    @Test public void disconnectReleasesOnlyNotesOwnedByThatSource() {
        Harness h = new Harness();
        h.addPart("piano", 6, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();
        router.send(sourceA, 0x90, 60, 100);
        router.send(sourceB, 0x90, 67, 100);
        router.releaseSource(sourceA);
        assertTrue(h.has(0x86, 60, 0));
        assertFalse(h.has(0x86, 67, 0));
        router.send(sourceB, 0x80, 67, 0);
        assertTrue(h.has(0x86, 67, 0));
    }

    @Test public void resetAllControllersDoesNotCancelAnotherSourcesSustain() {
        Harness h = new Harness();
        h.addPart("piano", 4, false, Arrays.asList(64, 121));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();

        router.send(sourceA, 0xB0, 64, 127);
        router.send(sourceB, 0xB0, 64, 127);
        router.send(sourceA, 0xB0, 121, 0);

        assertFalse("CC121 must not reach the shared destination while B owns Sustain",
                h.has(0xB4, 121, 0));
        assertFalse("A releasing its pedal must not release B's Sustain",
                h.has(0xB4, 64, 0));
        router.send(sourceB, 0xB0, 64, 0);
        assertTrue("The final pedal owner must release Sustain",
                h.has(0xB4, 64, 0));
    }

    @Test public void resetAllControllersIsForwardedWhenNoOtherSourceOwnsSustain() {
        Harness h = new Harness();
        h.addPart("piano", 4, false, Arrays.asList(64, 121));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();

        router.send(this, 0xB0, 121, 0);

        assertTrue(h.has(0xB4, 121, 0));
    }

    @Test public void defaultInstrumentPartControllerPolicyAllowsStandardMidiControls() {
        List<Integer> defaults = InstrumentPart.defaultForwardedControllers();
        for (int cc : new int[] {0, 1, 7, 10, 11, 64, 71, 74, 91, 93, 120, 121, 123})
            assertTrue("Expected default CC " + cc, defaults.contains(cc));
        for (int cc = 102; cc <= 117; cc++)
            assertFalse("Private app CC must not be forwarded: " + cc, defaults.contains(cc));
    }

    @Test public void controllerFiltersAndProgramChangePreferenceAreRespected() {
        Harness h = new Harness();
        h.addPart("synth", 7, false, Collections.singletonList(1));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("synth")));
        MidiPartRouter router = h.createRouter();
        router.send(this, 0xB0, 1, 80);
        router.send(this, 0xB0, 7, 100);
        router.send(this, 0xC0, 12, 0);
        assertTrue(h.has(0xB7, 1, 80));
        assertFalse(h.has(0xB7, 7, 100));
        assertEquals(0, h.count(0xC0));
    }

    @Test public void channelWideAllSoundOffDoesNotCutAnotherSource() {
        Harness h = new Harness();
        h.addPart("synth", 8, false, Arrays.asList(64, 120));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("synth")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();

        router.send(sourceA, 0x90, 60, 100);
        router.send(sourceB, 0x90, 67, 100);
        router.send(sourceA, 0xB0, 120, 0);

        assertTrue(h.has(0x88, 60, 0));
        assertFalse(h.has(0xB8, 120, 0));
        assertFalse(h.has(0x88, 67, 0));

        router.send(sourceB, 0x80, 67, 0);
        router.send(sourceA, 0xB0, 120, 0);
        assertTrue("CC120 can be forwarded after the other source releases its notes",
                h.has(0xB8, 120, 0));
    }

    @Test public void panicReleasesAllSourcesNotesAndSustain() {
        Harness h = new Harness();
        h.addPart("synth", 8, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("synth")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();

        router.send(sourceA, 0x90, 60, 100);
        router.send(sourceB, 0xB0, 64, 127);
        router.panic();

        assertTrue(h.has(0x88, 60, 0));
        assertTrue(h.has(0xB8, 120, 0));
        assertTrue(h.has(0xB8, 64, 0));
        assertEquals("Panic must release the note exactly once", 1, h.count(0x80));
    }

    @Test public void channelWideAllNotesOffDoesNotCutAnotherSource() {
        Harness h = new Harness();
        h.addPart("synth", 8, false, Arrays.asList(64, 123));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("synth")));
        MidiPartRouter router = h.createRouter();
        Object sourceA = new Object(), sourceB = new Object();
        router.send(sourceA, 0x90, 60, 100);
        router.send(sourceB, 0x90, 67, 100);
        router.send(sourceA, 0xB0, 123, 0);
        assertTrue(h.has(0x88, 60, 0));
        assertFalse(h.has(0xB8, 123, 0));
        assertFalse(h.has(0x88, 67, 0));
    }

    @Test public void programChangeIsForwardedOnlyWhenEnabledAndNotifiesListener() {
        Harness h = new Harness();
        h.addPart("synth", 9, true, Collections.emptyList());
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("synth")));
        MidiPartRouter router = h.createRouter();
        final int[] notification = {-1, -1};
        router.setProgramChangeListener((channel, program) -> {
            notification[0] = channel; notification[1] = program;
        });
        router.send(this, 0xC0, 42, 0);
        assertTrue(h.has(0xC9, 42, 0));
        assertEquals(9, notification[0]);
        assertEquals(42, notification[1]);
    }

    @Test public void routeChangesDoNotStrandNotesAlreadyHeldOnOldDestination() {
        Harness h = new Harness();
        h.addPart("piano", 2, false, Collections.singletonList(64));
        h.addPart("strings", 5, false, Collections.singletonList(64));
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("piano")));
        MidiPartRouter router = h.createRouter();
        Object source = new Object();

        router.send(source, 0x90, 60, 100);
        h.routes.clear();
        h.routes.add(new MidiInputRoute(0, Collections.singletonList("strings")));
        router.refresh();

        // The note-off must follow the destination that received its note-on,
        // not the newly selected route.
        router.send(source, 0x80, 60, 0);
        assertTrue(h.has(0x82, 60, 0));
        assertFalse(h.has(0x85, 60, 0));

        router.send(source, 0x90, 62, 100);
        router.send(source, 0x80, 62, 0);
        assertTrue(h.has(0x95, 62, 100));
        assertTrue(h.has(0x85, 62, 0));
    }

}
