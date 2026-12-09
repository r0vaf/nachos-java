/* Task 1, Test 4 (needs exec and join from Task 3):
 * only the root process can halt the machine. */
#include "syscall.h"
#include "stdio.h"

int main() {
    int pid, status;

    pid = exec("fshaltchild.coff", 0, 0);
    printf("root: exec returned %d\n", pid);
    join(pid, &status);
    printf("root: child finished, now the root calls halt()\n");
    halt();
    printf("root: FAIL, halt() returned\n");
    return 0;
}
