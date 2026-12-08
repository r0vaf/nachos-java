package nachos.userprog;

import nachos.threads.Lock;

import java.util.LinkedList;

/**
 * Keeps track of the free physical frames.
 */
public class FrameTable {
    public FrameTable(int numPhysPages) {
	freeFrames = new LinkedList<Integer>();
	for (int frame = 0; frame < numPhysPages; frame++)
	    freeFrames.add(frame);
	lock = new Lock();
    }

    /**
     * Take n frames off the free list. Returns null (and takes nothing)
     * if fewer than n frames are free.
     */
    public int[] allocate(int n) {
	lock.acquire();
	if (freeFrames.size() < n) {
	    lock.release();
	    return null;
	}
	int[] frames = new int[n];
	for (int i = 0; i < n; i++)
	    frames[i] = freeFrames.removeFirst();
	lock.release();
	return frames;
    }

    /** Put the given frames back on the free list. */
    public void free(int[] frames) {
	lock.acquire();
	for (int frame : frames)
	    freeFrames.add(frame);
	lock.release();
    }

    /** Number of free frames. */
    public int numFree() {
	lock.acquire();
	int count = freeFrames.size();
	lock.release();
	return count;
    }

    private LinkedList<Integer> freeFrames;
    private Lock lock;
}
