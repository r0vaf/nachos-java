// This is the where the thread waits, while waiting for the other thread to finish.
// Add this private field at the end of the KThread.java file.
private LinkedList<KThread> joinQueue = new LinkedList<KThread>();

// Add this at the top of KThread.java to be able to use LinkedList.
import java.util.LinkedList;

// Modified join() method in KThread.
public void join() {
	Lib.debug(dbgThread, "Joining to thread: " + toString());
	Lib.assertTrue(this != currentThread);
	boolean intStatus = Machine.interrupt().disable();

	// If the target is already finished, return immediately.
	if (this.status == statusFinished) {
		Machine.interrupt().restore(intStatus);
		return;
	}

	// Add the waiting thread to the queue.
	// Then put it to sleep while waiting for the joining thread to finish.
	this.joinQueue.add(current);
	KThread.sleep();

	Machine.interrupt().restore(intStatus);
}

// Modified finish() method in KThread.
public static void finish() {
	Lib.debug(dbgThread, "Finishing thread: " + currentThread.toString());

	Machine.interrupt().disable();
	KThread current = KThread.currentThread();
	Machine.autoGrader().finishingCurrentThread();

	Lib.assertTrue(toBeDestroyed == null);
	toBeDestroyed = currentThread;

	currentThread.status = statusFinished;

	// Wakes up the thread that is waiting in join().
	while (!current.joinQueue.isEmpty()) {
		KThread thread = current.joinQueue.removeFirst();
		thread.ready();
	}

	currentThread.status = statusFinished;

	sleep();
}

// Add this method near the end of selfTest() in KThread.java
joinTest();

/** Child thread used by the join tests: yields a few times, then marks itself done. */
private static class JoinChild implements Runnable {
	JoinChild(String label, int loops) {
		this.label = label;
		this.loops = loops;
	}

	public void run() {
		for (int i = 0; i < loops; i++) {
			System.out.println("*** " + label + " working " + i);
			KThread.yield();
		}
		done = true;
		System.out.println("*** " + label + " finished");
	}

	String label;
	int loops;
	boolean done = false;
}

private static void joinTest() {
	// Test 1: join a child thread, and verify it is finished running before join() returns.
	System.out.println("--- Join test 1: join a thread that is still running");
	JoinChild c1 = new JoinChild("child1", 5);
	KThread t1 = new KThread(c1).setName("child1");
	t1.fork();
	t1.join();
	Lib.assertTrue(c1.done, "join returned before child1 finished");
	System.out.println("--- Test 1 passed");

	// Test 2: join a finished thread, and check that join() returns immediately.
	System.out.println("--- Join test 2: join a thread that already finished");
	JoinChild c2 = new JoinChild("child2", 1);
	KThread t2 = new KThread(c2).setName("child2");
	t2.fork();
	while (t2.status != statusFinished)
		KThread.yield();
	t2.join();
	System.out.println("--- Test 2 passed");

	// Test 3: let a child thread run to completion (no join), and see if finish() works correctly.
	System.out.println("--- Join test 3: thread finishes normally without join");
	JoinChild c3 = new JoinChild("child3", 2);
	KThread t3 = new KThread(c3).setName("child3");
	t3.fork();
	while (t3.status != statusFinished)
		KThread.yield();
	Lib.assertTrue(c3.done);
	System.out.println("--- Test 3 passed");

	// Test 4: chained join (main -> A -> B), and check that it works correctly.
	System.out.println("--- Join test 4: chained joins (main -> A -> B)");
	final JoinChild cb = new JoinChild("B", 4);
	final KThread tb = new KThread(cb).setName("B");
	final boolean[] aSawB = new boolean[1];
	KThread ta = new KThread(new Runnable() {
		public void run() {
			tb.fork();
			tb.join();
			aSawB[0] = cb.done;
			System.out.println("*** A finished after joining B");
		}
	}).setName("A");
	ta.fork();
	ta.join();
	Lib.assertTrue(aSawB[0], "A returned from join before B finished");
	System.out.println("--- Test 4 passed");
}