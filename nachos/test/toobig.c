/* Task 2, Test 5: a program too big for memory is rejected. */
#include "syscall.h"
#include "stdio.h"

int main() {
    char *args[] = { "bigmem.coff" };
    int pid = exec("bigmem.coff", 1, args);
    printf("exec of bigmem.coff returned %d (expected -1)\n", pid);
    printf("parent still running\n");
    return 0;
}
