/* Task 2, Test 7: memory freed on abnormal exit. */
#include "syscall.h"
#include "stdio.h"

#define LOOPS 50

int main() {
    char *args[] = { "badchild.coff" };
    int i, pid, status, killed = 0;

    for (i = 0; i < LOOPS; i++) {
        pid = exec("badchild.coff", 1, args);
        if (pid < 0) {
            printf("exec FAILED on loop %d\n", i);
            return 1;
        }
        if (join(pid, &status) == 0)
            killed++;
    }
    printf("all %d execs succeeded, %d children killed\n", LOOPS, killed);
    return 0;
}
