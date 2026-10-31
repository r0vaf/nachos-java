# Dart's Notes — Nachos Phase 1

My tasks: **#2 Condition2** and **#4 Communicator**.

Build and run:

```bash
cd nachos/proj1 && make && ../bin/nachos
```

---

## Task 2: Condition2

File: `nachos/threads/Condition2.java`

### What it is

A condition variable lets a thread wait until something becomes true, without
burning CPU. It always works together with a lock:

```java
lock.acquire();
while (!ready)
    cond.sleep();   // let go of the lock and wait; get the lock back on wake-up
// ... do the work ...
lock.release();
```

Nachos already has `Condition`, which is built on semaphores. The assignment
asks for the same behaviour **without semaphores**, using interrupts instead.

### How the code works

The class keeps a wait queue of sleeping threads.

- **`sleep()`** turns interrupts off, adds the current thread to the wait
  queue, releases the lock, and blocks. When someone wakes it, it turns
  interrupts back on and takes the lock again before returning.
- **`wake()`** turns interrupts off, takes one thread off the wait queue (if
  there is one) and puts it on the ready queue.
- **`wakeAll()`** does the same, but for every waiting thread.

### Why interrupts are turned off

`sleep()` has to "release the lock" and "go to sleep" as one step. If another
thread ran in between, it could call `wake()` while nobody was in the queue
yet, and that wake-up would be lost forever. Nachos runs on one CPU and only
switches threads on a timer interrupt or a yield, so turning interrupts off
makes those steps happen together. The thread is in the queue *before* the
lock is released, so any later `wake()` will find it.

### Things to remember

- A woken thread does not run right away; it just becomes ready, and it still
  has to get the lock back. That is why callers use `while`, not `if`.
- `wake()` with no one waiting does nothing and is **not remembered**. This is
  the big difference from a semaphore's `V()`.

### Tests

`Condition2.selfTest()` runs from `ThreadedKernel.selfTest()`:

1. **Ping-pong**: two threads take turns printing; the order must alternate.
2. **wake() wakes one**: with two sleepers, one `wake()` frees exactly one.
3. **wakeAll() wakes all**: three sleepers all wake up.
4. **Wake with no waiters**: an early `wake()` does not wake a thread that
   goes to sleep later.

All four pass, also with random seeds (`../bin/nachos -s <number>`).

---

## Task 4: Communicator

Not started yet.
