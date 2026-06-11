package org.dummy.process;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

public class LauncherAntaresProcess {
    private static final Logger log = LoggerFactory.getLogger(LauncherAntaresProcess.class);
    private final AtomicBoolean wasInterrupted = new AtomicBoolean(false);
    // A regular boolean is not safe to use across multiple threads — one thread might read a stale value.
    // AtomicBoolean is a thread-safe version that guarantees all threads see the latest value immediately.

    public void compute() {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "/home/rtei-beg-see-ib/moj/DummyJava/antares/antares-8.3-solver",
                    "--force-parallel=" + Runtime.getRuntime().availableProcessors()
            );
            // Runtime.getRuntime().availableProcessors() asks the OS
            // how many CPU cores are available and passes that number to the solver.

            log.info("Launching Antares Simulator...");
            Process p = pb.start();

            Thread currentThread = Thread.currentThread();
            simulateProcessInterruption(currentThread);

            waitForProcess(p, wasInterrupted);
            log.info("Antares Simulator process finished");

            if (wasInterrupted.get()) {
                throw new Exception(); // should throw something more descriptive
            }

        } catch (Exception e) {
            log.error("Failed to run solver", e);
        }
    }

    private static void waitForProcess(Process process, AtomicBoolean wasInterrupted) {
        // Create a separate thread just for waiting
        // If that thread gets interrupted while waiting, it destroys the process and sets wasInterrupted to true
        // The main thread joins that waiting thread — meaning it blocks until the waiting thread finishes
        // If the main thread itself gets interrupted during join, it interrupts the waiting thread and sets the flag

        Thread t = new Thread(() -> {
            try {
                process.waitFor();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroy();
                wasInterrupted.set(true);
            }
        });
        t.setName("antares-process-wait");
        t.start();
        try {
            t.join();
        } catch (InterruptedException e) {
            t.interrupt();
            Thread.currentThread().interrupt();
            wasInterrupted.set(true);
        }
    }

    private void simulateProcessInterruption(Thread currentThread) {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(2000);
                currentThread.interrupt();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                wasInterrupted.set(true);
            }
        });
        t.setName("interruption-simulator");
        t.start();
    }
}