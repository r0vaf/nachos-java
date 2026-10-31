Dart's notes - Nachos Phase 1 (my tasks: Condition2 and Communicator)

Condition2

A condition variable lets a thread sleep until another thread tells it to wake up. Condition2 does the same job as Condition, but uses interrupts instead of semaphores.

sleep() turns off interrupts, puts the thread in a wait queue, releases the lock and sleeps. When woken, it takes the lock back. Turning off interrupts makes sure no wake() is lost between releasing the lock and sleeping. wake() moves one waiting thread to the ready queue, and wakeAll() moves all of them. If nobody is waiting, wake() does nothing.

The tests are in Condition2.selfTest() and they all pass.

Communicator

Not started yet.
