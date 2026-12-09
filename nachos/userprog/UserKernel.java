package nachos.userprog;

import nachos.machine.*;
import nachos.threads.*;
import nachos.userprog.*;

/**
 * A kernel that can support multiple user processes.
 */
public class UserKernel extends ThreadedKernel {
    /**
     * Allocate a new user kernel.
     */
    public UserKernel() {
	super();
    }

    /**
     * Initialize this kernel. Creates a synchronized console and sets the
     * processor's exception handler.
     */
    public void initialize(String[] args) {
	super.initialize(args);

	processLock = new Lock();
	frameTable = new FrameTable(Machine.processor().getNumPhysPages());

	console = new SynchConsole(Machine.console());
	
	Machine.processor().setExceptionHandler(new Runnable() {
		public void run() { exceptionHandler(); }
	    });
    }

    static Lock getProcessLock() {
	return processLock;
    }

    static int allocatePid() {
	processLock.acquire();
	int pid = nextPid++;
	processLock.release();
	return pid;
    }

    static void registerProcess() {
	processLock.acquire();
	activeProcessCount++;
	processLock.release();
    }

    static boolean unregisterProcess() {
	processLock.acquire();
	try {
	    Lib.assertTrue(activeProcessCount > 0);
	    activeProcessCount--;
	    return activeProcessCount == 0;
	}
	finally {
	    processLock.release();
	}
    }

    /**
     * Test the console device.
     */	
    public void selfTest() {
	super.selfTest();

	frameTableSelfTest();

	System.out.println("Testing the console device. Typed characters");
	System.out.println("will be echoed until q is typed.");

	char c;

	do {
	    c = (char) console.readByte(true);
	    console.writeByte(c);
	}
	while (c != 'q');

	System.out.println("");
    }

    /**
     * Task 2, Test 1: the frame table gives out each frame once and
     * free() returns frames.
     */
    private void frameTableSelfTest() {
	int before = frameTable.numFree();

	int[] frames = frameTable.allocate(10);
	Lib.assertTrue(frames != null && frames.length == 10);
	Lib.assertTrue(frameTable.numFree() == before - 10);
	for (int i = 0; i < frames.length; i++)
	    for (int j = i + 1; j < frames.length; j++)
		Lib.assertTrue(frames[i] != frames[j]);

	frameTable.free(frames);
	Lib.assertTrue(frameTable.numFree() == before);

	Lib.assertTrue(frameTable.allocate(before + 1) == null);
	Lib.assertTrue(frameTable.numFree() == before);

	System.out.println("FrameTable self-test passed");
    }

    /**
     * Returns the current process.
     *
     * @return	the current process, or <tt>null</tt> if no process is current.
     */
    public static UserProcess currentProcess() {
	if (!(KThread.currentThread() instanceof UThread))
	    return null;
	
	return ((UThread) KThread.currentThread()).process;
    }

    /**
     * The exception handler. This handler is called by the processor whenever
     * a user instruction causes a processor exception.
     *
     * <p>
     * When the exception handler is invoked, interrupts are enabled, and the
     * processor's cause register contains an integer identifying the cause of
     * the exception (see the <tt>exceptionZZZ</tt> constants in the
     * <tt>Processor</tt> class). If the exception involves a bad virtual
     * address (e.g. page fault, TLB miss, read-only, bus error, or address
     * error), the processor's BadVAddr register identifies the virtual address
     * that caused the exception.
     */
    public void exceptionHandler() {
	Lib.assertTrue(KThread.currentThread() instanceof UThread);

	UserProcess process = ((UThread) KThread.currentThread()).process;
	int cause = Machine.processor().readRegister(Processor.regCause);
	process.handleException(cause);
    }

    /**
     * Start running user programs, by creating a process and running a shell
     * program in it. The name of the shell program it must run is returned by
     * <tt>Machine.getShellProgramName()</tt>.
     *
     * @see	nachos.machine.Machine#getShellProgramName
     */
    public void run() {
	super.run();

	UserProcess process = UserProcess.newUserProcess();
	
	String shellProgram = Machine.getShellProgramName();	
	Lib.assertTrue(process.execute(shellProgram, new String[] { }));

	KThread.currentThread().finish();
    }

    /**
     * Terminate this kernel. Never returns.
     */
    public void terminate() {
	super.terminate();
    }

    /** Globally accessible reference to the synchronized console. */
    public static SynchConsole console;

    /** Shared table of free physical frames. */
    public static FrameTable frameTable;

    private static int nextPid = 1;
    private static int activeProcessCount = 0;
    private static Lock processLock;

    // dummy variables to make javac smarter
    private static Coff dummy1 = null;
}
