Dart's notes - Nachos Phase 1 (my tasks: Condition2 and Communicator)

Condition2

A condition variable lets a thread sleep until another thread tells it to wake up. Condition2 does the same job as Condition, but uses interrupts instead of semaphores.

sleep() turns off interrupts, puts the thread in a wait queue, releases the lock and sleeps. When woken, it takes the lock back. Turning off interrupts makes sure no wake() is lost between releasing the lock and sleeping. wake() moves one waiting thread to the ready queue, and wakeAll() moves all of them. If nobody is waiting, wake() does nothing.

The tests are in Condition2.selfTest() and they all pass.

Communicator

A communicator lets one thread hand a single number to another. speak() and listen() both wait until the other side shows up, then the word is passed over and both return. It uses one lock and three Condition2 variables.

There is a one-word slot. A speaker waits until the slot is free, puts its word in, wakes a listener, and then waits until a listener has taken the word before it frees the slot for the next speaker. A listener waits until a word is in the slot, takes it, and tells the speaker it is done. Because the slot stays busy until its own word is picked up, words from many speakers never overwrite each other, and each word goes to exactly one listener.

The tests are in Communicator.selfTest() and they all pass.
