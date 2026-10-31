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
    public void timerInterrupt() {
        long currentTime = Machine.timer().getTime();
        while(!waitQueue.isEmpty() && waitQueue.peekFirst().wakeTime <= currentTime){
            SleepingThread due = waitQueue.removeFirst();
            due.thread.ready();

        }
        KThread.currentThread().yield();
    }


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
        waitQueue.add(indx, sleepingThread);
        KThread.sleep();
        Machine.interrupt().restore(status);
    }

    public static void selfTest() {
        System.out.println("--- Alarm selfTest start ---");
        long[] durations = {3000, 1000, 2000};
        KThread[] threads = new KThread[durations.length];
        for (int i = 0; i < durations.length; i++) {
            final long duration = durations[i];

            KThread t = new KThread(new Runnable() {
                public void run() {
                    // Test 1: name of the thread
                    String name = KThread.currentThread().getName();

                    // Test 2: start time
                    long start = Machine.timer().getTime();
                    System.out.println(name + " start time = " + start
                            + ", waiting " + duration);

                    ThreadedKernel.alarm.waitUntil(duration);

                    // Test 3: wake time
                    long woke = Machine.timer().getTime();
                    System.out.println(name + " wake time  = " + woke
                            + " (waited " + (woke - start) + ")"
                            + (woke - start >= duration ? "" : "  ERROR: woke too early"));
                }
            });
            t.setName("alarmThread" + i);
            threads[i] = t;
            t.fork();
        }
        // Wait for all test threads to finish
        for (int i = 0; i < threads.length; i++) {
            threads[i].join();
        }
        System.out.println("--- Alarm selfTest end ---");
    }
}
