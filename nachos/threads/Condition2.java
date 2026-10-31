package nachos.threads;

import nachos.machine.*;

/**
 * An implementation of condition variables that disables interrupt()s for
 * synchronization.
 *
 * <p>
 * You must implement this.
 *
 * @see	nachos.threads.Condition
 */
public class Condition2 {
    /**
     * Allocate a new condition variable.
     *
     * @param	conditionLock	the lock associated with this condition
     *				variable. The current thread must hold this
     *				lock whenever it uses <tt>sleep()</tt>,
     *				<tt>wake()</tt>, or <tt>wakeAll()</tt>.
     */
    public Condition2(Lock conditionLock) {
	this.conditionLock = conditionLock;
    }

    /**
     * Atomically release the associated lock and go to sleep on this condition
     * variable until another thread wakes it using <tt>wake()</tt>. The
     * current thread must hold the associated lock. The thread will
     * automatically reacquire the lock before <tt>sleep()</tt> returns.
     */
    public void sleep() {
	Lib.assertTrue(conditionLock.isHeldByCurrentThread());

	// Interrupts stay disabled from enqueueing until we are blocked, so a
	// wake() from another thread cannot slip in between release() and
	// KThread.sleep() and get lost.
	boolean intStatus = Machine.interrupt().disable();

	waitQueue.waitForAccess(KThread.currentThread());
	conditionLock.release();
	KThread.sleep();

	Machine.interrupt().restore(intStatus);

	conditionLock.acquire();
    }

    /**
     * Wake up at most one thread sleeping on this condition variable. The
     * current thread must hold the associated lock.
     */
    public void wake() {
	Lib.assertTrue(conditionLock.isHeldByCurrentThread());

	boolean intStatus = Machine.interrupt().disable();

	KThread thread = waitQueue.nextThread();
	if (thread != null)
	    thread.ready();

	Machine.interrupt().restore(intStatus);
    }

    /**
     * Wake up all threads sleeping on this condition variable. The current
     * thread must hold the associated lock.
     */
    public void wakeAll() {
	Lib.assertTrue(conditionLock.isHeldByCurrentThread());

	boolean intStatus = Machine.interrupt().disable();

	KThread thread;
	while ((thread = waitQueue.nextThread()) != null)
	    thread.ready();

	Machine.interrupt().restore(intStatus);
    }

    /**
     * Test that this module is working.
     */
    public static void selfTest() {
	Lib.debug(dbgCondition, "Enter Condition2.selfTest");

	pingPongTest();
	wakeOneTest();
	wakeAllTest();
	wakeWithNoWaitersTest();
    }

    /**
     * Two threads take turns using one lock, one condition variable and a
     * shared turn flag. If sleep() or wake() were broken, the output would
     * not alternate or the program would hang.
     */
    private static void pingPongTest() {
	System.out.println("--- Condition2 test 1: ping-pong between two threads");

	final Lock lock = new Lock();
	final Condition2 cond = new Condition2(lock);
	final int[] turn = { 0 };
	final int rounds = 3;

	KThread pong = new KThread(new Runnable() {
		public void run() {
		    for (int i = 0; i < rounds; i++) {
			lock.acquire();
			while (turn[0] != 1)
			    cond.sleep();
			System.out.println("*** pong " + i);
			turn[0] = 0;
			cond.wake();
			lock.release();
		    }
		}
	    }).setName("pong");
	pong.fork();

	for (int i = 0; i < rounds; i++) {
	    lock.acquire();
	    while (turn[0] != 0)
		cond.sleep();
	    System.out.println("*** ping " + i);
	    turn[0] = 1;
	    cond.wake();
	    lock.release();
	}

	pong.join();
	Lib.assertTrue(turn[0] == 0);
	System.out.println("--- Test 1 passed");
    }

    /**
     * wake() must wake exactly one sleeper, even when several are waiting.
     */
    private static void wakeOneTest() {
	System.out.println("--- Condition2 test 2: wake() wakes only one thread");

	final Lock lock = new Lock();
	final Condition2 cond = new Condition2(lock);
	final int[] sleeping = { 0 };
	final int[] woken = { 0 };

	KThread[] sleepers = new KThread[2];
	for (int i = 0; i < sleepers.length; i++) {
	    final String name = "sleeper" + i;
	    sleepers[i] = new KThread(new Runnable() {
		    public void run() {
			lock.acquire();
			sleeping[0]++;
			cond.sleep();
			woken[0]++;
			System.out.println("*** " + name + " woken");
			lock.release();
		    }
		}).setName(name);
	    sleepers[i].fork();
	}

	waitForSleepers(lock, sleeping, sleepers.length);

	lock.acquire();
	cond.wake();
	lock.release();
	for (int i = 0; i < 10; i++)
	    KThread.yield();
	Lib.assertTrue(woken[0] == 1);

	lock.acquire();
	cond.wake();
	lock.release();
	for (int i = 0; i < sleepers.length; i++)
	    sleepers[i].join();
	Lib.assertTrue(woken[0] == 2);
	System.out.println("--- Test 2 passed");
    }

    /**
     * wakeAll() must wake every sleeper.
     */
    private static void wakeAllTest() {
	System.out.println("--- Condition2 test 3: wakeAll() wakes every thread");

	final Lock lock = new Lock();
	final Condition2 cond = new Condition2(lock);
	final int[] sleeping = { 0 };
	final int[] woken = { 0 };

	KThread[] sleepers = new KThread[3];
	for (int i = 0; i < sleepers.length; i++) {
	    final String name = "sleeper" + i;
	    sleepers[i] = new KThread(new Runnable() {
		    public void run() {
			lock.acquire();
			sleeping[0]++;
			cond.sleep();
			woken[0]++;
			System.out.println("*** " + name + " woken");
			lock.release();
		    }
		}).setName(name);
	    sleepers[i].fork();
	}

	waitForSleepers(lock, sleeping, sleepers.length);

	lock.acquire();
	cond.wakeAll();
	lock.release();
	for (int i = 0; i < sleepers.length; i++)
	    sleepers[i].join();
	Lib.assertTrue(woken[0] == sleepers.length);
	System.out.println("--- Test 3 passed");
    }

    /**
     * A wake() with nobody waiting does nothing; it is not remembered like a
     * semaphore V(). A thread that sleeps afterwards still has to wait for
     * the next wake().
     */
    private static void wakeWithNoWaitersTest() {
	System.out.println("--- Condition2 test 4: wake() with no waiters is not remembered");

	final Lock lock = new Lock();
	final Condition2 cond = new Condition2(lock);
	final int[] sleeping = { 0 };
	final boolean[] woken = { false };

	lock.acquire();
	cond.wake();
	cond.wakeAll();
	lock.release();

	KThread sleeper = new KThread(new Runnable() {
		public void run() {
		    lock.acquire();
		    sleeping[0]++;
		    cond.sleep();
		    woken[0] = true;
		    lock.release();
		}
	    }).setName("late sleeper");
	sleeper.fork();

	waitForSleepers(lock, sleeping, 1);
	for (int i = 0; i < 10; i++)
	    KThread.yield();
	Lib.assertTrue(!woken[0]);

	lock.acquire();
	cond.wake();
	lock.release();
	sleeper.join();
	Lib.assertTrue(woken[0]);
	System.out.println("--- Test 4 passed");
    }

    /**
     * Yield until <i>count</i> threads have announced that they are about to
     * sleep. Each sleeper increments the counter and calls sleep() while
     * holding the lock, so once we can acquire the lock and see the full
     * count, all of them are on the wait queue.
     */
    private static void waitForSleepers(Lock lock, int[] sleeping, int count) {
	while (true) {
	    lock.acquire();
	    boolean allAsleep = (sleeping[0] == count);
	    lock.release();
	    if (allAsleep)
		return;
	    KThread.yield();
	}
    }

    private static final char dbgCondition = 'c';

    private Lock conditionLock;
    private ThreadQueue waitQueue =
	ThreadedKernel.scheduler.newThreadQueue(false);
}
