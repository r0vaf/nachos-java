package nachos.userprog;

import nachos.machine.*;
import nachos.threads.*;
import nachos.userprog.*;

import java.io.EOFException;
import java.util.HashMap;
import java.util.Map;

/**
 * Encapsulates the state of a user process that is not contained in its
 * user thread (or threads). This includes its address translation state, a
 * file table, and information about the program being executed.
 *
 * <p>
 * This class is extended by other classes to support additional functionality
 * (such as additional syscalls).
 *
 * @see	nachos.vm.VMProcess
 * @see	nachos.network.NetProcess
 */
public class UserProcess {
    /**
     * Allocate a new process.
     */
    public UserProcess() {
	pid = UserKernel.allocatePid();
	// page table is built in loadSections(), once numPages is known
	pageTable = null;

	// Task 1: every process starts with the console open as
	// file descriptors 0 (input) and 1 (output)
	fileTable = new OpenFile[maxOpenFiles];
	fileTable[0] = UserKernel.console.openForReading();
	fileTable[1] = UserKernel.console.openForWriting();

	// the first process created is the root process; only it may halt
	if (rootProcess == null)
	    rootProcess = this;
    }
    
    /**
     * Allocate and return a new process of the correct class. The class name
     * is specified by the <tt>nachos.conf</tt> key
     * <tt>Kernel.processClassName</tt>.
     *
     * @return	a new process of the correct class.
     */
    public static UserProcess newUserProcess() {
	return (UserProcess)Lib.constructObject(Machine.getProcessClassName());
    }

    /**
     * Execute the specified program with the specified arguments. Attempts to
     * load the program, and then forks a thread to run it.
     *
     * @param	name	the name of the file containing the executable.
     * @param	args	the arguments to pass to the executable.
     * @return	<tt>true</tt> if the program was successfully executed.
     */
    public boolean execute(String name, String[] args) {
	executeLock.acquire();
	try {
	    if (userThread != null || !load(name, args))
		return false;

	    userThread = new UThread(this);
	    userThread.setName(name);
	    UserKernel.registerProcess();
	}
	finally {
	    executeLock.release();
	}

	userThread.fork();
	return true;
    }

    /**
     * Save the state of this process in preparation for a context switch.
     * Called by <tt>UThread.saveState()</tt>.
     */
    public void saveState() {
    }

    /**
     * Restore the state of this process after a context switch. Called by
     * <tt>UThread.restoreState()</tt>.
     */
    public void restoreState() {
	Machine.processor().setPageTable(pageTable);
    }

    /**
     * Read a null-terminated string from this process's virtual memory. Read
     * at most <tt>maxLength + 1</tt> bytes from the specified address, search
     * for the null terminator, and convert it to a <tt>java.lang.String</tt>,
     * without including the null terminator. If no null terminator is found,
     * returns <tt>null</tt>.
     *
     * @param	vaddr	the starting virtual address of the null-terminated
     *			string.
     * @param	maxLength	the maximum number of characters in the string,
     *				not including the null terminator.
     * @return	the string read, or <tt>null</tt> if no null terminator was
     *		found.
     */
    public String readVirtualMemoryString(int vaddr, int maxLength) {
	Lib.assertTrue(maxLength >= 0);

	byte[] bytes = new byte[maxLength+1];

	int bytesRead = readVirtualMemory(vaddr, bytes);

	for (int length=0; length<bytesRead; length++) {
	    if (bytes[length] == 0)
		return new String(bytes, 0, length);
	}

	return null;
    }

    /**
     * Transfer data from this process's virtual memory to all of the specified
     * array. Same as <tt>readVirtualMemory(vaddr, data, 0, data.length)</tt>.
     *
     * @param	vaddr	the first byte of virtual memory to read.
     * @param	data	the array where the data will be stored.
     * @return	the number of bytes successfully transferred.
     */
    public int readVirtualMemory(int vaddr, byte[] data) {
	return readVirtualMemory(vaddr, data, 0, data.length);
    }

    /**
     * Transfer data from this process's virtual memory to the specified array.
     * This method handles address translation details. This method must
     * <i>not</i> destroy the current process if an error occurs, but instead
     * should return the number of bytes successfully copied (or zero if no
     * data could be copied).
     *
     * @param	vaddr	the first byte of virtual memory to read.
     * @param	data	the array where the data will be stored.
     * @param	offset	the first byte to write in the array.
     * @param	length	the number of bytes to transfer from virtual memory to
     *			the array.
     * @return	the number of bytes successfully transferred.
     */
    public int readVirtualMemory(int vaddr, byte[] data, int offset,
				 int length) {
	if (offset < 0 || length < 0 || offset+length > data.length)
	    return 0;
	if (pageTable == null)
	    return 0;

	byte[] memory = Machine.processor().getMemory();

	int copied = 0;
	while (copied < length) {
	    int address = vaddr + copied;
	    int vpn = Processor.pageFromAddress(address);
	    int pageOffset = Processor.offsetFromAddress(address);
	    if (vpn < 0 || vpn >= pageTable.length || !pageTable[vpn].valid)
		break;
	    int amount = Math.min(length - copied, pageSize - pageOffset);
	    int physicalAddress = pageTable[vpn].ppn*pageSize + pageOffset;
	    System.arraycopy(memory, physicalAddress, data, offset+copied, amount);
	    pageTable[vpn].used = true;
	    copied += amount;
	}

	return copied;
    }

    /**
     * Transfer all data from the specified array to this process's virtual
     * memory.
     * Same as <tt>writeVirtualMemory(vaddr, data, 0, data.length)</tt>.
     *
     * @param	vaddr	the first byte of virtual memory to write.
     * @param	data	the array containing the data to transfer.
     * @return	the number of bytes successfully transferred.
     */
    public int writeVirtualMemory(int vaddr, byte[] data) {
	return writeVirtualMemory(vaddr, data, 0, data.length);
    }

    /**
     * Transfer data from the specified array to this process's virtual memory.
     * This method handles address translation details. This method must
     * <i>not</i> destroy the current process if an error occurs, but instead
     * should return the number of bytes successfully copied (or zero if no
     * data could be copied).
     *
     * @param	vaddr	the first byte of virtual memory to write.
     * @param	data	the array containing the data to transfer.
     * @param	offset	the first byte to transfer from the array.
     * @param	length	the number of bytes to transfer from the array to
     *			virtual memory.
     * @return	the number of bytes successfully transferred.
     */
    public int writeVirtualMemory(int vaddr, byte[] data, int offset,
				  int length) {
	if (offset < 0 || length < 0 || offset+length > data.length)
	    return 0;
	if (pageTable == null)
	    return 0;

	byte[] memory = Machine.processor().getMemory();

	int copied = 0;
	while (copied < length) {
	    int address = vaddr + copied;
	    int vpn = Processor.pageFromAddress(address);
	    int pageOffset = Processor.offsetFromAddress(address);
	    if (vpn < 0 || vpn >= pageTable.length || !pageTable[vpn].valid
		|| pageTable[vpn].readOnly)
		break;
	    int amount = Math.min(length - copied, pageSize - pageOffset);
	    int physicalAddress = pageTable[vpn].ppn*pageSize + pageOffset;
	    System.arraycopy(data, offset+copied, memory, physicalAddress, amount);
	    pageTable[vpn].used = true;
	    pageTable[vpn].dirty = true;
	    copied += amount;
	}

	return copied;
    }

    /**
     * Load the executable with the specified name into this process, and
     * prepare to pass it the specified arguments. Opens the executable, reads
     * its header information, and copies sections and arguments into this
     * process's virtual memory.
     *
     * @param	name	the name of the file containing the executable.
     * @param	args	the arguments to pass to the executable.
     * @return	<tt>true</tt> if the executable was successfully loaded.
     */
    private boolean load(String name, String[] args) {
	Lib.debug(dbgProcess, "UserProcess.load(\"" + name + "\")");
	
	OpenFile executable = ThreadedKernel.fileSystem.open(name, false);
	if (executable == null) {
	    Lib.debug(dbgProcess, "\topen failed");
	    return false;
	}

	try {
	    coff = new Coff(executable);
	}
	catch (EOFException e) {
	    executable.close();
	    Lib.debug(dbgProcess, "\tcoff load failed");
	    return false;
	}

	// make sure the sections are contiguous and start at page 0
	numPages = 0;
	for (int s=0; s<coff.getNumSections(); s++) {
	    CoffSection section = coff.getSection(s);
	    if (section.getFirstVPN() != numPages) {
		coff.close();
		Lib.debug(dbgProcess, "\tfragmented executable");
		return false;
	    }
	    numPages += section.getLength();
	}

	// make sure the argv array will fit in one page
	byte[][] argv = new byte[args.length][];
	int argsSize = 0;
	for (int i=0; i<args.length; i++) {
	    argv[i] = args[i].getBytes();
	    // 4 bytes for argv[] pointer; then string plus one for null byte
	    argsSize += 4 + argv[i].length + 1;
	}
	if (argsSize > pageSize) {
	    coff.close();
	    Lib.debug(dbgProcess, "\targuments too long");
	    return false;
	}

	// program counter initially points at the program entry point
	initialPC = coff.getEntryPoint();	

	// next comes the stack; stack pointer initially points to top of it
	numPages += stackPages;
	initialSP = numPages*pageSize;

	// and finally reserve 1 page for arguments
	numPages++;

	if (!loadSections())
	    return false;

	// store arguments in last page
	int entryOffset = (numPages-1)*pageSize;
	int stringOffset = entryOffset + args.length*4;

	this.argc = args.length;
	this.argv = entryOffset;
	
	for (int i=0; i<argv.length; i++) {
	    byte[] stringOffsetBytes = Lib.bytesFromInt(stringOffset);
	    Lib.assertTrue(writeVirtualMemory(entryOffset,stringOffsetBytes) == 4);
	    entryOffset += 4;
	    Lib.assertTrue(writeVirtualMemory(stringOffset, argv[i]) ==
		       argv[i].length);
	    stringOffset += argv[i].length;
	    Lib.assertTrue(writeVirtualMemory(stringOffset,new byte[] { 0 }) == 1);
	    stringOffset += 1;
	}

	return true;
    }

    /**
     * Allocates memory for this process, and loads the COFF sections into
     * memory. If this returns successfully, the process will definitely be
     * run (this is the last step in process initialization that can fail).
     *
     * @return	<tt>true</tt> if the sections were successfully loaded.
     */
    protected boolean loadSections() {
	int[] frames = UserKernel.frameTable.allocate(numPages);
	if (frames == null) {
	    coff.close();
	    Lib.debug(dbgProcess, "\tinsufficient physical memory");
	    return false;
	}

	pageTable = new TranslationEntry[numPages];
	for (int vpn=0; vpn<numPages; vpn++)
	    pageTable[vpn] = new TranslationEntry(vpn, frames[vpn],
						  true, false, false, false);

	// load sections
	for (int s=0; s<coff.getNumSections(); s++) {
	    CoffSection section = coff.getSection(s);
	    
	    Lib.debug(dbgProcess, "\tinitializing " + section.getName()
		      + " section (" + section.getLength() + " pages)");

	    for (int i=0; i<section.getLength(); i++) {
		int vpn = section.getFirstVPN()+i;

		pageTable[vpn].readOnly = section.isReadOnly();
		section.loadPage(i, pageTable[vpn].ppn);
	    }
	}

	// zero the stack pages and the argument page
	byte[] memory = Machine.processor().getMemory();
	for (int vpn=numPages-stackPages-1; vpn<numPages; vpn++) {
	    int start = pageTable[vpn].ppn*pageSize;
	    java.util.Arrays.fill(memory, start, start+pageSize, (byte) 0);
	}

	return true;
    }

    /**
     * Release any resources allocated by <tt>loadSections()</tt>.
     */
    protected void unloadSections() {
	if (pageTable == null)
	    return;

	int[] frames = new int[pageTable.length];
	for (int vpn=0; vpn<pageTable.length; vpn++)
	    frames[vpn] = pageTable[vpn].ppn;
	UserKernel.frameTable.free(frames);

	pageTable = null;
    }

    /**
     * Initialize the processor's registers in preparation for running the
     * program loaded into this process. Set the PC register to point at the
     * start function, set the stack pointer register to point at the top of
     * the stack, set the A0 and A1 registers to argc and argv, respectively,
     * and initialize all other registers to 0.
     */
    public void initRegisters() {
	Processor processor = Machine.processor();

	// by default, everything's 0
	for (int i=0; i<processor.numUserRegisters; i++)
	    processor.writeRegister(i, 0);

	// initialize PC and SP according
	processor.writeRegister(Processor.regPC, initialPC);
	processor.writeRegister(Processor.regSP, initialSP);

	// initialize the first two argument registers to argc and argv
	processor.writeRegister(Processor.regA0, argc);
	processor.writeRegister(Processor.regA1, argv);
    }

    /**
     * Handle the halt() system call. 
     */
    private int handleHalt() {
	// only the root process may halt the machine; ignore anyone else
	if (this != rootProcess)
	    return 0;

	Machine.halt();
	
	Lib.assertNotReached("Machine.halt() did not halt machine!");
	return 0;
    }

    /**
     * Handle the creat() system call: open the named file, creating it if
     * it does not exist.
     */
    private int handleCreate(int nameAddr) {
	return openFile(nameAddr, true);
    }

    /**
     * Handle the open() system call: open the named file, which must
     * already exist.
     */
    private int handleOpen(int nameAddr) {
	return openFile(nameAddr, false);
    }

    /**
     * Shared code for creat() and open(). Returns the new file descriptor,
     * or -1 on any error.
     */
    private int openFile(int nameAddr, boolean create) {
	String name = readVirtualMemoryString(nameAddr, maxStringLength);
	if (name == null)
	    return -1;

	// find a free slot first, so we never open a file we cannot keep
	int fd = -1;
	for (int i = 0; i < maxOpenFiles; i++) {
	    if (fileTable[i] == null) {
		fd = i;
		break;
	    }
	}
	if (fd == -1)
	    return -1;

	// open the file if it exists; open(name, true) would empty it
	OpenFile file = ThreadedKernel.fileSystem.open(name, false);
	if (file == null && create)
	    file = ThreadedKernel.fileSystem.open(name, true);
	if (file == null)
	    return -1;

	fileTable[fd] = file;
	return fd;
    }

    /**
     * Handle the read() system call. Returns the number of bytes read, or
     * -1 on any error.
     */
    private int handleRead(int fd, int bufferAddr, int count) {
	OpenFile file = getFile(fd);
	if (file == null || !validCount(count)
	    || !validBuffer(bufferAddr, count, true))
	    return -1;

	byte[] data = new byte[count];
	int n = file.read(data, 0, count);
	if (n < 0)
	    return -1;

	if (writeVirtualMemory(bufferAddr, data, 0, n) < n)
	    return -1;

	return n;
    }

    /**
     * Handle the write() system call. Returns the number of bytes written,
     * or -1 on any error.
     */
    private int handleWrite(int fd, int bufferAddr, int count) {
	OpenFile file = getFile(fd);
	if (file == null || !validCount(count)
	    || !validBuffer(bufferAddr, count, false))
	    return -1;

	byte[] data = new byte[count];
	if (readVirtualMemory(bufferAddr, data, 0, count) < count)
	    return -1;

	int n = file.write(data, 0, count);
	if (n < count)
	    return -1;

	return n;
    }

    /**
     * Handle the close() system call. Returns 0 on success, or -1 if fd is
     * not an open file descriptor.
     */
    private int handleClose(int fd) {
	OpenFile file = getFile(fd);
	if (file == null)
	    return -1;

	file.close();
	fileTable[fd] = null;
	return 0;
    }

    /**
     * Handle the unlink() system call. Returns 0 on success, or -1 on any
     * error.
     */
    private int handleUnlink(int nameAddr) {
	String name = readVirtualMemoryString(nameAddr, maxStringLength);
	if (name == null)
	    return -1;

	return ThreadedKernel.fileSystem.remove(name) ? 0 : -1;
    }

    /**
     * Close every file this process still has open. Called when the process
     * exits (Task 3), whether it exits normally or is killed.
     */
    protected void closeAllFiles() {
	for (int fd = 0; fd < maxOpenFiles; fd++) {
	    if (fileTable[fd] != null) {
		fileTable[fd].close();
		fileTable[fd] = null;
	    }
	}
    }

    /**
     * Return the open file for fd, or null if fd is out of range or not
     * open.
     */
    private OpenFile getFile(int fd) {
	if (fd < 0 || fd >= maxOpenFiles)
	    return null;
	return fileTable[fd];
    }

    /**
     * A count is valid if it is not negative and not bigger than this
     * process's whole address space; no user buffer can be bigger than
     * that, and the check keeps the kernel's temporary array small.
     */
    private boolean validCount(int count) {
	return count >= 0 && count <= numPages*pageSize;
    }

    /**
     * Check that every page of the user buffer [vaddr, vaddr+count) is
     * mapped, and not read-only if the kernel will write into it. Checking
     * first means a bad buffer fails before the file position moves.
     */
    private boolean validBuffer(int vaddr, int count, boolean writing) {
	if (count == 0)
	    return true;
	if (pageTable == null)
	    return false;

	long first = vaddr & 0xFFFFFFFFL;
	long last = first + count - 1;
	for (long vpn = first / pageSize; vpn <= last / pageSize; vpn++) {
	    if (vpn >= pageTable.length || !pageTable[(int) vpn].valid)
		return false;
	    if (writing && pageTable[(int) vpn].readOnly)
		return false;
	}
	return true;
    }


    private int handleExec(int file, int argc, int argv) {
	final int pointerSize = 4;
	if (file <= 0 || argc < 0 || argc > pageSize / (pointerSize + 1))
	    return -1;

	String name = readVirtualMemoryString(file, maxStringLength);
	if (name == null || !name.endsWith(".coff"))
	    return -1;

	long lastPointerByte = (long) argv + (long) argc * pointerSize - 1;
	if (argc > 0 && (argv <= 0 || lastPointerByte > Integer.MAX_VALUE))
	    return -1;

	String[] args = new String[argc];
	byte[] pointerBytes = new byte[pointerSize];
	int argsSize = argc * (pointerSize + 1);
	for (int i = 0; i < argc; i++) {
	    int pointerAddress = argv + i * pointerSize;
	    if (readVirtualMemory(pointerAddress, pointerBytes) != pointerSize)
		return -1;

	    int stringAddress = Lib.bytesToInt(pointerBytes, 0);
	    if (stringAddress <= 0)
		return -1;
	    String arg = readVirtualMemoryString(stringAddress, maxStringLength);
	    if (arg == null)
		return -1;

	    argsSize += arg.getBytes().length;
	    if (argsSize > pageSize)
		return -1;
	    args[i] = arg;
	}

	UserProcess child = newUserProcess();
	Lock processLock = UserKernel.getProcessLock();
	processLock.acquire();
	try {
	    child.parent = this;
	    children.put(child.pid, child);
	}
	finally {
	    processLock.release();
	}

	if (child.execute(name, args))
	    return child.pid;

	processLock.acquire();
	try {
	    children.remove(child.pid);
	    child.parent = null;
	}
	finally {
	    processLock.release();
	}
	child.closeAllFiles();
	return -1;
    }

    private void finishProcess(int status, boolean normalExit) {
	Lock processLock = UserKernel.getProcessLock();
	processLock.acquire();
	try {
	    if (exitStarted)
		return;
	    Lib.assertTrue(userThread == KThread.currentThread());
	    exitStarted = true;
	}
	finally {
	    processLock.release();
	}

	closeAllFiles();
	unloadSections();
	if (coff != null) {
	    coff.close();
	    coff = null;
	}

	processLock.acquire();
	try {
	    exitStatus = status;
	    exitedNormally = normalExit;
	    for (UserProcess child : children.values())
		child.parent = null;
	    children.clear();
	}
	finally {
	    processLock.release();
	}

	boolean lastProcess = UserKernel.unregisterProcess();
	processLock.acquire();
	try {
	    // Join can collect the status once both cleanup and unregistration are done.
	    exited = true;
	}
	finally {
	    processLock.release();
	}

	if (lastProcess)
	    Machine.halt();
	else
	    KThread.finish();
    }

    private int handleExit(int status) {
	finishProcess(status, true);
	Lib.assertNotReached("exit returned");
	return 0;
    }

    private int handleJoin(int processID, int statusAddress) {
	Lock processLock = UserKernel.getProcessLock();
	UserProcess child;
	UThread threadToJoin;
	processLock.acquire();
	try {
	    child = children.get(processID);
	    if (child == null || child.parent != this || child.userThread == null)
		return -1;
	    threadToJoin = child.exited ? null : child.userThread;
	}
	finally {
	    processLock.release();
	}

	if (threadToJoin != null)
	    threadToJoin.join();

	processLock.acquire();
	try {
	    if (!child.exited || children.get(processID) != child)
		return -1;

	    if (child.exitedNormally) {
		byte[] statusBytes = Lib.bytesFromInt(child.exitStatus);
		if (!canWriteJoinStatus(statusAddress) ||
		    writeVirtualMemory(statusAddress, statusBytes) != 4)
		    return -1;
	    }

	    children.remove(processID);
	    child.parent = null;
	    return child.exitedNormally ? 1 : 0;
	}
	finally {
	    processLock.release();
	}
    }

    private boolean canWriteJoinStatus(int address) {
	if (address <= 0 || address > Integer.MAX_VALUE - 3 || pageTable == null)
	    return false;

	int firstPage = Processor.pageFromAddress(address);
	int lastPage = Processor.pageFromAddress(address + 3);
	if (lastPage >= pageTable.length)
	    return false;

	int numPhysPages = Machine.processor().getNumPhysPages();
	for (int vpn = firstPage; vpn <= lastPage; vpn++) {
	    TranslationEntry entry = pageTable[vpn];
	    if (entry == null || !entry.valid || entry.readOnly ||
		entry.ppn < 0 || entry.ppn >= numPhysPages)
		return false;
	}
	return true;
    }

    private static final int
        syscallHalt = 0,
	syscallExit = 1,
	syscallExec = 2,
	syscallJoin = 3,
	syscallCreate = 4,
	syscallOpen = 5,
	syscallRead = 6,
	syscallWrite = 7,
	syscallClose = 8,
	syscallUnlink = 9;

    /**
     * Handle a syscall exception. Called by <tt>handleException()</tt>. The
     * <i>syscall</i> argument identifies which syscall the user executed:
     *
     * <table>
     * <tr><td>syscall#</td><td>syscall prototype</td></tr>
     * <tr><td>0</td><td><tt>void halt();</tt></td></tr>
     * <tr><td>1</td><td><tt>void exit(int status);</tt></td></tr>
     * <tr><td>2</td><td><tt>int  exec(char *name, int argc, char **argv);
     * 								</tt></td></tr>
     * <tr><td>3</td><td><tt>int  join(int pid, int *status);</tt></td></tr>
     * <tr><td>4</td><td><tt>int  creat(char *name);</tt></td></tr>
     * <tr><td>5</td><td><tt>int  open(char *name);</tt></td></tr>
     * <tr><td>6</td><td><tt>int  read(int fd, char *buffer, int size);
     *								</tt></td></tr>
     * <tr><td>7</td><td><tt>int  write(int fd, char *buffer, int size);
     *								</tt></td></tr>
     * <tr><td>8</td><td><tt>int  close(int fd);</tt></td></tr>
     * <tr><td>9</td><td><tt>int  unlink(char *name);</tt></td></tr>
     * </table>
     * 
     * @param	syscall	the syscall number.
     * @param	a0	the first syscall argument.
     * @param	a1	the second syscall argument.
     * @param	a2	the third syscall argument.
     * @param	a3	the fourth syscall argument.
     * @return	the value to be returned to the user.
     */
    public int handleSyscall(int syscall, int a0, int a1, int a2, int a3) {
	switch (syscall) {
	case syscallHalt:
	    return handleHalt();
	case syscallCreate:
	    return handleCreate(a0);
	case syscallOpen:
	    return handleOpen(a0);
	case syscallRead:
	    return handleRead(a0, a1, a2);
	case syscallWrite:
	    return handleWrite(a0, a1, a2);
	case syscallClose:
	    return handleClose(a0);
	case syscallUnlink:
	    return handleUnlink(a0);


	case syscallExec:
	    return handleExec(a0, a1, a2);

	case syscallExit:
	    return handleExit(a0);

	case syscallJoin:
	    return handleJoin(a0, a1);

	default:
	    Lib.debug(dbgProcess, "Unknown syscall " + syscall);
	    Lib.assertNotReached("Unknown system call!");
	}
	return 0;
    }

    /**
     * Handle a user exception. Called by
     * <tt>UserKernel.exceptionHandler()</tt>. The
     * <i>cause</i> argument identifies which exception occurred; see the
     * <tt>Processor.exceptionZZZ</tt> constants.
     *
     * @param	cause	the user exception that occurred.
     */
    public void handleException(int cause) {
	Processor processor = Machine.processor();

	switch (cause) {
	case Processor.exceptionSyscall:
	    int result = handleSyscall(processor.readRegister(Processor.regV0),
				       processor.readRegister(Processor.regA0),
				       processor.readRegister(Processor.regA1),
				       processor.readRegister(Processor.regA2),
				       processor.readRegister(Processor.regA3)
				       );
	    processor.writeRegister(Processor.regV0, result);
	    processor.advancePC();
	    break;				       
				       
	default:
	    Lib.assertTrue(cause > Processor.exceptionSyscall &&
			   cause < Processor.exceptionNames.length);
	    Lib.debug(dbgProcess, "Unhandled user exception: " +
		      Processor.exceptionNames[cause]);
	    finishProcess(-1, false);
	}
    }

    /** The program being run by this process. */
    protected Coff coff;

    /** This process's page table. */
    protected TranslationEntry[] pageTable;
    /** The number of contiguous pages occupied by the program. */
    protected int numPages;

    /** The number of pages in the program's stack. */
    protected final int stackPages = 8;
    
    private int initialPC, initialSP;
    private int argc, argv;

    private final int pid;
    private UserProcess parent;
    private final Map<Integer, UserProcess> children =
	new HashMap<Integer, UserProcess>();
    private int exitStatus;
    private boolean exitedNormally;
    private boolean exitStarted;
    private boolean exited;
    private UThread userThread;
    private final Lock executeLock = new Lock();
	
    private static final int pageSize = Processor.pageSize;
    private static final char dbgProcess = 'a';

    /** Task 1: this process's open files, indexed by file descriptor. */
    protected OpenFile[] fileTable;

    /** The number of files a process can have open at once. */
    protected static final int maxOpenFiles = 16;

    /** The longest string argument (file name) accepted, in bytes. */
    private static final int maxStringLength = 256;

    /** The first process created. Only it may call halt(). */
    private static UserProcess rootProcess = null;
}
