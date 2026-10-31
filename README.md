# README — Nachos Phase 1

## Group Members

Group Number: 4

Group Members:
- Livinska, Anna
- Zheng, Xingyu
- Hao, Haiqi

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