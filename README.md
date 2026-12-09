# README — Nachos

## Group Members

Group Number: 4

Group Members:
- Livinska, Anna
- Zheng, Xingyu
- Hao, Haiqi

# Phase 1

## 1. Project Overview

This project is Phase 1 of the Nachos operating system assignment. It focuses on thread synchronization and scheduling.

We implemented and tested the following five tasks:

1. KThread.join()
2. Condition2
3. Alarm
4. Communicator
5. ReactWater

Each task was tested using its selfTest() method.

## 2. Requirements and Dependencies

- Nachos Version: 5.0j
- Java Version: Java 8
- Operating System Used for Testing: Windows
- Java Development Kit (JDK) is required for compilation and execution.

No additional third-party libraries are required for the tested modules.

## 3. How to Compile and Run

Open a terminal and navigate to the nachos/proj1 directory.

Compile the Java source files using:

    javac -classpath . -d . -sourcepath ../.. -g ../threads/*.java ../machine/*.java ../security/*.java ../ag/*.java

Run Nachos using:

    java -cp . nachos.machine.Machine

The program will initialize Nachos and execute the selfTest() methods called by ThreadedKernel.selfTest().

After the tests finish, Nachos will display:

    Machine halting!

It will also display system statistics, including timer ticks and I/O information.

## 4. Testing

We tested all five main tasks independently.

The results were:

    KThread.join(): 4 tests passed
    Condition2: 4 tests passed
    Alarm: 3 tests passed
    Communicator: 4 tests passed
    ReactWater: 6 tests passed

All 21 recorded test cases passed.

For detailed testing methods, expected results, actual results, and complete console output, please see the TESTCASES file.

## 5. Known Bugs and Limitations

No errors or assertion failures were observed during the recorded tests.

In the ReactWater test with three hydrogen threads and one oxygen thread, one extra hydrogen thread remains waiting because there are not enough atoms to form another water molecule. This is expected behavior.

The tests cover the main synchronization cases, but they do not cover every possible thread scheduling situation.

## 6. Extra Credit

None

# Phase 2

## 1. Project Overview

Phase 2 of the Nachos assignment adds support for user programs (multiprogramming). It has three tasks:

1. File system calls (creat, open, read, write, close, unlink) — Zheng, Xingyu
2. Support for multiprogramming (frame table, page tables, virtual memory copies) — Livinska, Anna
3. System calls exec, join and exit — Hao, Haiqi

## 2. Requirements and Dependencies

- Nachos Version: 5.0j
- Java Version: Java 8 (on Java 17 or newer, add `-Djava.security.manager=allow` to the java command)
- A MIPS cross-compiler is needed to build the C test programs in nachos/test (set ARCHDIR to its directory).

## 3. How to Compile and Run

Build the C test programs in the nachos/test directory:

    make

Build Nachos in the nachos/proj2 directory:

    make

Run a user program from the nachos/proj2 directory:

    java -cp . nachos.machine.Machine -x <program>.coff

## 4. Task 1 — File System Calls

### Files

- nachos/userprog/UserProcess.java — new fields fileTable (16 OpenFile slots per process) and rootProcess; the constructor opens the console as file descriptors 0 and 1; handleSyscall() handles creat, open, read, write, close and unlink; handleHalt() only halts for the root process; closeAllFiles() is provided for exit in Task 3.
- nachos/test/Makefile — Task 1 test programs added to TARGETS.

### How it works

- A file descriptor is the index into the process's own file table, so different processes can use the same number for different files. close() empties the slot so the number can be reused.
- creat() first opens an existing file without truncating it, and only creates a new empty file if it does not exist.
- A free slot is found before the file is opened, so a full table never leaves a file open by mistake.
- All user pointers go through readVirtualMemory(), writeVirtualMemory() and readVirtualMemoryString() (at most 256 bytes). If fewer bytes are copied than needed, the call returns -1.
- read() and write() return -1 for a bad descriptor, a negative count, or a count larger than the process's whole address space, so the kernel never allocates a huge buffer.
- read() and write() check that every page of the user buffer is mapped (and, for read, not read-only) before touching the file, so a bad buffer returns -1 and the file position does not move.
- Only the first process created (the root) can halt the machine; halt() from any other process returns 0 and does nothing.

### Testing

| Test | Program | Expected result |
|---|---|---|
| 1. Console | fsconsole.coff | "Hello" printed, write returns 6; typed characters echoed until q |
| 2. File operations | fsfiles.coff | 16 checks PASS: data read back matches, missing file gives -1, descriptors 2–15 then -1, closed 5 reused, unlink works |
| 3. Bad arguments | fsbadargs.coff | 17 checks PASS: bad addresses, long name, bad descriptors, bad counts and read-only buffer all return -1; program keeps running |
| 4. halt from a child | fshalt.coff (fshaltchild) | child's halt() is ignored; machine stops at the root's halt() |

Tests 1–3 pass (tested on macOS, Java 21). Test 4 needs exec and join from Task 3.

Note: UserKernel.selfTest() still runs the console echo test first, so type q once before the user program starts.

## 5. Task 2 — Multiprogramming

### Files

- nachos/userprog/FrameTable.java (new) — list of free physical frames, protected by a lock. Methods: allocate(n), free(frames), numFree().
- nachos/userprog/UserKernel.java — new static field frameTable, created in initialize(); frame table self-test added to selfTest().
- nachos/userprog/UserProcess.java — the constructor no longer builds a page table; loadSections() allocates frames and builds the page table; unloadSections() returns the frames; readVirtualMemory() and writeVirtualMemory() translate addresses page by page.
- nachos/Makefile — FrameTable added to the userprog list.
- nachos/test/Makefile — Task 2 test programs added to TARGETS.

### How it works

- Each process gets exactly numPages frames from the shared frame table. Allocation is all or nothing, so a failed exec never keeps frames.
- The frames do not have to be next to each other, so gaps left by processes that exited are reused.
- Read-only COFF sections (for example .text) are marked read-only in the page table.
- readVirtualMemory() and writeVirtualMemory() copy at most one page at a time and translate each page using the process's own page table. On a bad address they stop and return the number of bytes copied instead of crashing the kernel.
- unloadSections() returns all frames and sets the page table to null, so frames are never freed twice.

### Testing

| Test | Program | Expected result |
|---|---|---|
| 1. Frame table | selfTest() at startup | "FrameTable self-test passed" |
| 2. Single program | halt.coff, matmult.coff | halt stops the machine; matmult gives the correct result |
| 3. No overlap | memparent.coff (memchild) | both children report their array unchanged |
| 4. Gaps used | gapparent.coff (gapchild) | exec of D succeeds |
| 5. Too big | toobig.coff (bigmem) | exec returns -1; parent keeps running |
| 6. Freed on exit | freeok.coff (okchild) | all 50 execs succeed |
| 7. Freed when killed | freebad.coff (badchild) | all 50 execs succeed; children are killed |
| 8. Read-only pages | roparent.coff (rochild) | child is killed; parent keeps running |
| 9. Page boundaries | pagecross.coff | 3000 bytes written and read back, 0 mismatches |
| 10. Bad addresses | badaddr.coff | every call returns -1; program keeps running |

Tests 3–8 need exec, join and exit from Task 3, and tests 3–10 use the file system calls from Task 1 to print results. For detailed results and console output, see the TESTCASES file.

### Known Bugs and Limitations

- Test 4 does not use exactly three processes A, B and C. The parent keeps starting waiting children until memory is full, so nachos.conf does not need to be changed.

## 6. Task 3 — Process Management

`exec`, `join`, and `exit` implement process creation, direct-child waiting, and normal or abnormal exit. Argument pointers and exit statuses use four-byte little-endian encoding. Exit closes descriptors and releases memory. Children can continue after their parent exits, and Nachos halts after the last active process exits.

All three required C tests passed in Java 8 Nachos using MIPS ECOFF binaries built with the UCSD course toolchain.

| Scenario | C sources in `nachos/test` | Observed result |
|---|---|---|
| Successful argument passing | `task3_args_parent.c`, `task3_args_child.c` | The child verified four arguments, including an empty string, and exited with `42`. The parent received `42` through `join` and exited with `0`. |
| Invalid join status pointers | `task3_invalid_status.c` (reuses `task3_args_child.c`) | `NULL` and an unmapped address returned `-1`. A valid retry collected status `42`, and a repeated join returned `-1`. The parent exited with `0`. |
| Parent exits before its child | `task3_orphan_parent.c`, `task3_orphan_child.c` (reuses `task3_args_child.c`) | The parent exited first. The child continued executing, exited with `43`, and Nachos halted afterwards. |

From the project root, set `ARCHDIR` to the directory containing the UCSD MIPS cross-compiler tools. Use Java 8 for the kernel commands below.

```sh
make -B -C nachos/test ARCHDIR="$ARCHDIR" \
  task3_args_parent.coff task3_args_child.coff task3_invalid_status.coff \
  task3_orphan_parent.coff task3_orphan_child.coff
make -C nachos/proj2

cd nachos/proj2
java -cp . nachos.machine.Machine -d tM -x task3_args_parent.coff
java -cp . nachos.machine.Machine -d tM -x task3_invalid_status.coff
java -cp . nachos.machine.Machine -d tM -x task3_orphan_parent.coff
```

Type `q` at the console self-test before each run. Check the exit status and thread trace to verify the results and exit order.
