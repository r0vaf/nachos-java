/* Task 2, Test 6: memory freed on normal exit. */
#include "syscall.h"
#include "stdio.h"

#define LOOPS 50

int main() {
    char *args[] = { "okchild.coff" };
    int i, pid, status;

    for (i = 0; i < LOOPS; i++) {
        pid = exec("okchild.coff", 1, args);
        if (pid < 0) {
            printf("exec FAILED on loop %d\n", i);
            return 1;
        }
        join(pid, &status);
    }
    printf("all %d execs succeeded\n", LOOPS);
    return 0;
}
