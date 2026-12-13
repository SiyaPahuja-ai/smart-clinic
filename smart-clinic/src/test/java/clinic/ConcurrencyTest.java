package clinic;

import clinic.concurrent.ArrivalBuffer;
import clinic.io.AppConfig;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyTest {
    @Test void t12_producerBlocksWhenBufferFullNothingLost() throws Exception {
        ArrivalBuffer<Integer> buf = new ArrivalBuffer<>(5);
        List<Integer> got = Collections.synchronizedList(new ArrayList<>());
        Thread producer = new Thread(() -> { try { for (int i = 0; i < 30; i++) buf.put(i); } catch (InterruptedException e) { } }, "prod");
        producer.start();
        Thread.sleep(300);
        assertEquals(5, buf.size());                                          // full
        assertEquals(Thread.State.WAITING, producer.getState());              // producer is blocked in wait()
        Thread consumer = new Thread(() -> { try { for (int i = 0; i < 30; i++) got.add(buf.take()); } catch (InterruptedException e) { } }, "cons");
        consumer.start();
        producer.join(5000); consumer.join(5000);
        assertEquals(30, got.size());
        for (int i = 0; i < 30; i++) assertEquals(i, got.get(i));             // order preserved, none lost
    }
    @Test void interruptEndsBlockedConsumerQuickly() throws Exception {
        ArrivalBuffer<Integer> buf = new ArrivalBuffer<>(2);
        Thread c = new Thread(() -> { try { buf.take(); } catch (InterruptedException e) { } });
        c.start(); Thread.sleep(100);
        assertEquals(Thread.State.WAITING, c.getState());
        c.interrupt(); c.join(1000);
        assertEquals(Thread.State.TERMINATED, c.getState());
    }
    @Test void simulationRunsServesPatientsAndStopsCleanly() throws Exception {
        Fixture f = new Fixture();
        f.ctx.simulation.setTiming(20, 40, 30, 60);
        f.ctx.simulation.start(2);
        Thread.sleep(1500);
        f.ctx.simulation.stop();
        assertTrue(f.ctx.simulation.produced.get() > 5, "produced " + f.ctx.simulation.produced);
        assertTrue(f.ctx.simulation.served.get() > 0);
        assertFalse(f.ctx.simulation.isRunning());
        for (String[] row : f.ctx.monitor.snapshot()) if (!row[0].equals("Swing EDT")) assertEquals("TERMINATED", row[2], row[0]);
        // nobody is left stuck in consultation
        assertNull(f.ctx.queue.servingFor(f.doc.getId()));
    }
    @Test void backgroundThreadsAreDaemonsAndShutDown() throws Exception {
        AppContext ctx = AppContext.create(new AppConfig().set("storage", "memory").set("demo.seed", "false"));
        ctx.startBackground();
        assertTrue(ctx.reminderThread().isDaemon());
        assertTrue(ctx.autosaveThread().isDaemon());
        Thread.sleep(200);
        ctx.shutdown();
        assertEquals(Thread.State.TERMINATED, ctx.reminderThread().getState());
        assertEquals(Thread.State.TERMINATED, ctx.autosaveThread().getState());
    }
}
