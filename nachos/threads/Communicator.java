package nachos.threads;

import nachos.machine.*;

/**
 * A <i>communicator</i> allows threads to synchronously exchange 32-bit
 * messages. Multiple threads can be waiting to <i>speak</i>,
 * and multiple threads can be waiting to <i>listen</i>. But there should never
 * be a time when both a speaker and a listener are waiting, because the two
 * threads can be paired off at this point.
 */
public class Communicator {
    /**
     * Allocate a new communicator.
     */
    public Communicator() {
	lock = new Lock();
	speakerCond = new Condition2(lock);
	listenerCond = new Condition2(lock);
	ackCond = new Condition2(lock);
    }

    /**
     * Wait for a thread to listen through this communicator, and then transfer
     * <i>word</i> to the listener.
     *
     * <p>
     * Does not return until this thread is paired up with a listening thread.
     * Exactly one listener should receive <i>word</i>.
     *
     * @param	word	the integer to transfer.
     */
    public void speak(int word) {
	lock.acquire();

	// Only one speaker at a time may own the one-word slot.
	while (slotBusy)
	    speakerCond.sleep();

	slotBusy = true;
	this.word = word;
	wordReady = true;
	listenerCond.wake();

	// Stay until a listener has taken our word. The slot stays busy the
	// whole time, so no other speaker can overwrite it.
	while (wordReady)
	    ackCond.sleep();

	slotBusy = false;
	speakerCond.wake();

	lock.release();
    }

    /**
     * Wait for a thread to speak through this communicator, and then return
     * the <i>word</i> that thread passed to <tt>speak()</tt>.
     *
     * @return	the integer transferred.
     */
    public int listen() {
	lock.acquire();

	while (!wordReady)
	    listenerCond.sleep();

	int received = word;
	wordReady = false;
	ackCond.wake();

	lock.release();

	return received;
    }

    /**
     * Test that this module is working.
     */
    public static void selfTest() {
	speakerFirstTest();
	listenerFirstTest();
	speakerWaitsForListenerTest();
	manySpeakersAndListenersTest();
    }

    /**
     * A speaker starts first and the main thread listens afterwards.
     */
    private static void speakerFirstTest() {
	System.out.println("--- Communicator test 1: speaker first, then listener");

	final Communicator comm = new Communicator();

	KThread speaker = new KThread(new Runnable() {
		public void run() {
		    comm.speak(42);
		    System.out.println("*** speaker returned after saying 42");
		}
	    }).setName("speaker");
	speaker.fork();
	KThread.yield();

	int word = comm.listen();
	System.out.println("*** listener heard " + word);
	speaker.join();

	Lib.assertTrue(word == 42);
	System.out.println("--- Test 1 passed");
    }

    /**
     * A listener starts first and the main thread speaks afterwards.
     */
    private static void listenerFirstTest() {
	System.out.println("--- Communicator test 2: listener first, then speaker");

	final Communicator comm = new Communicator();
	final int[] heard = { -1 };

	KThread listener = new KThread(new Runnable() {
		public void run() {
		    heard[0] = comm.listen();
		    System.out.println("*** listener heard " + heard[0]);
		}
	    }).setName("listener");
	listener.fork();
	KThread.yield();

	comm.speak(7);
	System.out.println("*** speaker returned after saying 7");
	listener.join();

	Lib.assertTrue(heard[0] == 7);
	System.out.println("--- Test 2 passed");
    }

    /**
     * speak() must not return while nobody is listening.
     */
    private static void speakerWaitsForListenerTest() {
	System.out.println("--- Communicator test 3: speaker blocks until someone listens");

	final Communicator comm = new Communicator();
	final boolean[] returned = { false };

	KThread speaker = new KThread(new Runnable() {
		public void run() {
		    comm.speak(5);
		    returned[0] = true;
		}
	    }).setName("speaker");
	speaker.fork();

	for (int i = 0; i < 10; i++)
	    KThread.yield();
	Lib.assertTrue(!returned[0]);
	System.out.println("*** speaker still waiting with no listener");

	int word = comm.listen();
	speaker.join();

	Lib.assertTrue(word == 5 && returned[0]);
	System.out.println("*** speaker returned once the word was heard");
	System.out.println("--- Test 3 passed");
    }

    /**
     * Several speakers and listeners share one communicator. Every word must
     * be heard exactly once and everybody must return.
     */
    private static void manySpeakersAndListenersTest() {
	System.out.println("--- Communicator test 4: 5 speakers and 5 listeners");

	final Communicator comm = new Communicator();
	final int n = 5;
	final int[] timesHeard = new int[n];

	KThread[] threads = new KThread[2 * n];
	for (int i = 0; i < n; i++) {
	    final int word = i;
	    threads[2 * i] = new KThread(new Runnable() {
		    public void run() {
			comm.speak(word);
		    }
		}).setName("speaker" + i);
	    threads[2 * i + 1] = new KThread(new Runnable() {
		    public void run() {
			int heard = comm.listen();
			timesHeard[heard]++;
			System.out.println("*** " + KThread.currentThread().getName()
					   + " heard " + heard);
		    }
		}).setName("listener" + i);
	}

	// Start all the listeners before the speakers, to make sure several
	// threads are waiting on each side at the same time.
	for (int i = 0; i < n; i++)
	    threads[2 * i + 1].fork();
	for (int i = 0; i < n; i++)
	    threads[2 * i].fork();

	for (int i = 0; i < threads.length; i++)
	    threads[i].join();

	for (int i = 0; i < n; i++)
	    Lib.assertTrue(timesHeard[i] == 1);
	System.out.println("--- Test 4 passed");
    }

    private Lock lock;
    private Condition2 speakerCond;
    private Condition2 listenerCond;
    private Condition2 ackCond;

    private int word;
    private boolean wordReady = false;
    private boolean slotBusy = false;
}
