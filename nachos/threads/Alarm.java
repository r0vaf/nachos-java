package nachos.threads;
import java.util.LinkedList;
import nachos.machine.*;
public class Alarm {
    private LinkedList<SleepingThread> waitQueue;
    public Alarm(){
        waitQueue = new LinkedList<SleepingThread>();
	    Machine.timer().setInterruptHandler(new Runnable() {
		    public void run() { timerInterrupt(); }
	    });
    }

    private static class SleepingThread implements Comparable<SleepingThread>{
        KThread thread;
        long wakeTime;
         SleepingThread(KThread Thread, long WakeTime ){
            thread = Thread;
            wakeTime = WakeTime;
        }
        public int compareTo(SleepingThread OtherThread){
            if(this.wakeTime < OtherThread.wakeTime){
                return -1;
            }else if(this.wakeTime > OtherThread.wakeTime){
                return 1;
            }else{
                return 0;
            }
        }
    }

    /**
     * The timer interrupt handler. This is called by the machine's timer
     * periodically (approximately every 500 clock ticks). Causes the current
     * thread to yield, forcing a context switch if there is another thread
     * that should be run.
     */
    public void timerInterrupt() {
	KThread.currentThread().yield();
    }

    /**
     * Put the current thread to sleep for at least <i>x</i> ticks,
     * waking it up in the timer interrupt handler. The thread must be
     * woken up (placed in the scheduler ready set) during the first timer
     * interrupt where
     *
     * <p><blockquote>
     * (current time) >= (WaitUntil called time)+(x)
     * </blockquote>
     *
     * @param	x	the minimum number of clock ticks to wait.
     *
     * @see	nachos.machine.Timer#getTime()
     */
    public void waitUntil(long x) {
        if(x <= 0 ){
            return;
        }
        long wakeTime = Machine.timer().getTime() + x;
        SleepingThread sleepingThread = new SleepingThread(KThread.currentThread(),wakeTime);
        boolean status = Machine.interrupt().disable();
        int indx = 0;
        while( indx < waitQueue.size() && waitQueue.get(indx).compareTo(sleepingThread) <= 0){
            indx++;
        }
        waitQueue.add(sleepingThread);
        KThread.sleep();
        Machine.interrupt().restore(status);
    }
}
