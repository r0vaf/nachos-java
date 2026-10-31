package nachos.threads;

import nachos.machine.*;
import java.util.Random;

public class ReactWater {
    private Lock lock;
    private Condition2 hCondition;
    private Condition2 oCondition;
    private int hArrived, hServed, oArrived, oServed;
    private int waterCount; // only used by selfTest to count molecules

    public ReactWater(){
        lock = new Lock();
        hCondition = new Condition2(lock);
        oCondition = new Condition2(lock);
        hArrived = 0;
        hServed = 0;
        oArrived = 0;
        oServed = 0;
        waterCount = 0;
    }

    public void hReady(){
        lock.acquire();
        int ticket = hArrived;
        hArrived = hArrived + 1;
        tryReaction();
        while(ticket >= hServed){
            hCondition.sleep();
        }
        lock.release();
    }

    public void oReady(){
        lock.acquire();
        int ticket = oArrived;
        oArrived = oArrived + 1;
        tryReaction();
        while(ticket >= oServed){
            oCondition.sleep();
        }
        lock.release();
    }

    public void tryReaction(){
        if((hArrived - hServed) >= 2 && (oArrived - oServed) >= 1){
            makeWater();
            hServed += 2;
            oServed += 1;
            hCondition.wakeAll();
            oCondition.wakeAll();
        }
    }

    public void makeWater(){
        waterCount++;
        System.out.println("Water was made!!!");
    }

    // ------------------------------------------------------------------
    // Tests (design doc Task 5, tests 1-6)
    // ------------------------------------------------------------------

    /** Creates (but does not fork) an atom thread; sets done[i] when it returns. */
    private static KThread makeAtom(final ReactWater rw, final boolean isH,
                                    final boolean[] done, final int i) {
        KThread t = new KThread(new Runnable() {
            public void run() {
                if (isH) rw.hReady(); else rw.oReady();
                done[i] = true;
                System.out.println("*** " + KThread.currentThread().getName() + " returned");
            }
        });
        t.setName((isH ? "H" : "O") + i);
        return t;
    }

    /** Lets the other threads run for a while. */
    private static void pause() {
        ThreadedKernel.alarm.waitUntil(1000);
    }

    private static void report(boolean ok, int n) {
        System.out.println("--- ReactWater test " + n + (ok ? " passed" : " FAILED"));
    }

    public static void selfTest() {

        // Test 1: two H and one O -> water is made, all three return
        System.out.println("--- ReactWater test 1: 2 H + 1 O make water");
        {
            ReactWater rw = new ReactWater();
            boolean[] done = new boolean[3];
            KThread[] t = { makeAtom(rw, true, done, 0),
                    makeAtom(rw, true, done, 1),
                    makeAtom(rw, false, done, 2) };
            for (KThread k : t) k.fork();
            for (KThread k : t) k.join();
            report(rw.waterCount == 1 && done[0] && done[1] && done[2], 1);
        }

        // Test 2: O arrives first and waits for both H
        System.out.println("--- ReactWater test 2: O waits for two H");
        {
            ReactWater rw = new ReactWater();
            boolean[] done = new boolean[3];
            KThread o = makeAtom(rw, false, done, 0);
            o.fork();
            pause();
            boolean waitedWithNoH = !done[0];
            KThread h1 = makeAtom(rw, true, done, 1);
            h1.fork();
            pause();
            boolean waitedWithOneH = !done[0];
            KThread h2 = makeAtom(rw, true, done, 2);
            h2.fork();
            o.join(); h1.join(); h2.join();
            report(waitedWithNoH && waitedWithOneH && rw.waterCount == 1, 2);
        }

        // Test 3: two H arrive first and wait for the O
        System.out.println("--- ReactWater test 3: two H wait for O");
        {
            ReactWater rw = new ReactWater();
            boolean[] done = new boolean[3];
            KThread h0 = makeAtom(rw, true, done, 0);
            KThread h1 = makeAtom(rw, true, done, 1);
            h0.fork(); h1.fork();
            pause();
            boolean hWaited = !done[0] && !done[1];
            KThread o = makeAtom(rw, false, done, 2);
            o.fork();
            h0.join(); h1.join(); o.join();
            report(hWaited && rw.waterCount == 1, 3);
        }

        // Test 4: 10 H and 5 O in random order -> water made 5 times
        System.out.println("--- ReactWater test 4: 10 H + 5 O in random order");
        {
            ReactWater rw = new ReactWater();
            int n = 15;
            boolean[] isH = new boolean[n];
            for (int i = 0; i < 10; i++) isH[i] = true;
            Random rand = new Random(42);           // fixed seed -> repeatable run
            for (int i = n - 1; i > 0; i--) {       // shuffle arrival order
                int j = rand.nextInt(i + 1);
                boolean tmp = isH[i]; isH[i] = isH[j]; isH[j] = tmp;
            }
            boolean[] done = new boolean[n];
            KThread[] t = new KThread[n];
            for (int i = 0; i < n; i++) {
                t[i] = makeAtom(rw, isH[i], done, i);
                t[i].fork();
            }
            for (int i = 0; i < n; i++) t[i].join();
            boolean allDone = true;
            for (int i = 0; i < n; i++) allDone = allDone && done[i];
            report(rw.waterCount == 5 && allDone, 4);
        }

        // Test 5: three H and one O -> one water, one H left waiting
        System.out.println("--- ReactWater test 5: 3 H + 1 O leaves one H");
        {
            ReactWater rw = new ReactWater();
            boolean[] done = new boolean[4];
            KThread h0 = makeAtom(rw, true, done, 0);
            KThread h1 = makeAtom(rw, true, done, 1);
            KThread h2 = makeAtom(rw, true, done, 2);
            KThread o  = makeAtom(rw, false, done, 3);
            h0.fork(); h1.fork(); h2.fork(); o.fork();
            o.join();
            pause();
            int hReturned = (done[0] ? 1 : 0) + (done[1] ? 1 : 0) + (done[2] ? 1 : 0);
            // the leftover H stays blocked forever (expected), so it is not joined
            report(rw.waterCount == 1 && hReturned == 2 && !done[2], 5);
        }

        // Test 6: atoms are used in the order they arrived
        System.out.println("--- ReactWater test 6: earliest atoms are used first");
        {
            ReactWater rw = new ReactWater();
            boolean[] done = new boolean[6];
            KThread[] h = new KThread[4];
            for (int i = 0; i < 4; i++) {
                h[i] = makeAtom(rw, true, done, i);
                h[i].fork();
            }
            pause();
            KThread o1 = makeAtom(rw, false, done, 4);
            o1.fork();
            o1.join();
            pause();
            boolean firstTwoUsed = done[0] && done[1] && !done[2] && !done[3];
            KThread o2 = makeAtom(rw, false, done, 5);
            o2.fork();
            for (int i = 0; i < 4; i++) h[i].join();
            o2.join();
            report(firstTwoUsed && rw.waterCount == 2, 6);
        }
    }
}