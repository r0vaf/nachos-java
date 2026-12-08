/* Task 2, Test 4: gaps in memory are used.
 * A waits, B exits right away, then C... are exec'd until memory is full.
 * After B is joined, D only fits by using B's freed frames plus the
 * frames left over at the end, which are not next to each other. */
#include "syscall.h"
#include "stdio.h"

#define MAX 20

int main() {
    char *waitArgs[] = { "gapchild.coff", "wait" };
    char *quickArgs[] = { "gapchild.coff", "quick" };
    int pids[MAX];
    int n = 0, i, b, d, status;

    pids[n++] = exec("gapchild.coff", 2, waitArgs);   /* A */
    b = exec("gapchild.coff", 2, quickArgs);          /* B */

    /* C...: fill memory until exec fails */
    while (n < MAX) {
        int pid = exec("gapchild.coff", 2, waitArgs);
        if (pid < 0)
            break;
        pids[n++] = pid;
    }
    printf("memory full after %d waiting children\n", n);

    join(b, &status);                                 /* B has exited */

    d = exec("gapchild.coff", 2, quickArgs);          /* D */
    if (d < 0) {
        printf("exec of D FAILED\n");
    } else {
        join(d, &status);
        printf("exec of D succeeded, D exit status %d\n", status);
    }

    for (i = 0; i < n; i++)
        join(pids[i], &status);
    return 0;
}
